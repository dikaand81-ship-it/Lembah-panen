package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import com.example.data.Season
import com.example.data.WeatherType
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class FarmSfx {
    HOE,
    WATER,
    HARVEST,
    AXE_CHOP,
    PICKAXE_MINE,
    COIN,
    COOK,
    HEART,
    ANIMAL,
    FESTIVAL,
    UI_TAP,
    DOG_BARK,
    CRAFT
}

/**
 * Self-contained procedural pastoral BGM & tactile SFX synthesizer using Android AudioTrack.
 * Adapts chord progressions & tempo to Season and layers soft rain ambiance during HUJAN/BADAI.
 * Zero external audio files, zero permissions required, and safe against AudioTrack failures.
 */
class FarmAudioEngine {

    private class ActiveVoice(
        val startSample: Long,
        val durationSamples: Int,
        val freqStart: Float,
        val freqEnd: Float,
        val amplitude: Float,
        val noiseMix: Float = 0f,
        val harmonics: Float = 0.25f
    )

    private val sampleRate = 22050
    private val isRunning = AtomicBoolean(false)
    private val isPaused = AtomicBoolean(false)
    private val isMuted = AtomicBoolean(false)

    @Volatile
    private var currentSeason: Season = Season.SEMI

    @Volatile
    private var currentWeather: WeatherType = WeatherType.CERAH

    @Volatile
    private var sampleCursor: Long = 0L

    private val sfxVoices = CopyOnWriteArrayList<ActiveVoice>()
    private var workerThread: Thread? = null
    private var audioTrack: AudioTrack? = null

    fun start() {
        if (isRunning.getAndSet(true)) return
        val thread = Thread({ runAudioLoop() }, "LembahPanen-Audio")
        thread.isDaemon = true
        workerThread = thread
        thread.start()
    }

    fun pause() {
        isPaused.set(true)
        try {
            audioTrack?.pause()
        } catch (_: Exception) {
        }
    }

    fun resume() {
        isPaused.set(false)
        try {
            if (!isMuted.get()) {
                audioTrack?.play()
            }
        } catch (_: Exception) {
        }
    }

    fun setMuted(muted: Boolean) {
        isMuted.set(muted)
        if (muted) {
            sfxVoices.clear()
        }
    }

    fun isMuted(): Boolean = isMuted.get()

    fun updateAmbience(season: Season, weather: WeatherType) {
        currentSeason = season
        currentWeather = weather
    }

    fun playSfx(sfx: FarmSfx) {
        if (isMuted.get() || isPaused.get()) return
        val now = sampleCursor
        when (sfx) {
            FarmSfx.HOE -> {
                sfxVoices.add(ActiveVoice(now, (sampleRate * 0.14f).toInt(), 165f, 68f, 0.36f, noiseMix = 0.55f))
            }
            FarmSfx.WATER -> {
                sfxVoices.add(ActiveVoice(now, (sampleRate * 0.22f).toInt(), 420f, 880f, 0.22f, noiseMix = 0.45f))
                sfxVoices.add(ActiveVoice(now + 1200, (sampleRate * 0.16f).toInt(), 620f, 1080f, 0.18f, noiseMix = 0.25f))
            }
            FarmSfx.HARVEST -> {
                sfxVoices.add(ActiveVoice(now, (sampleRate * 0.12f).toInt(), 523.25f, 659.25f, 0.28f, harmonics = 0.35f))
                sfxVoices.add(ActiveVoice(now + 1800, (sampleRate * 0.18f).toInt(), 783.99f, 1046.5f, 0.28f, harmonics = 0.35f))
            }
            FarmSfx.AXE_CHOP -> {
                sfxVoices.add(ActiveVoice(now, (sampleRate * 0.11f).toInt(), 210f, 95f, 0.40f, noiseMix = 0.5f))
                sfxVoices.add(ActiveVoice(now + 900, (sampleRate * 0.09f).toInt(), 310f, 180f, 0.22f, noiseMix = 0.3f))
            }
            FarmSfx.PICKAXE_MINE -> {
                sfxVoices.add(ActiveVoice(now, (sampleRate * 0.18f).toInt(), 1320f, 980f, 0.30f, noiseMix = 0.20f, harmonics = 0.55f))
                sfxVoices.add(ActiveVoice(now + 600, (sampleRate * 0.15f).toInt(), 1760f, 1540f, 0.22f, harmonics = 0.4f))
            }
            FarmSfx.COIN -> {
                sfxVoices.add(ActiveVoice(now, (sampleRate * 0.10f).toInt(), 987.77f, 987.77f, 0.25f, harmonics = 0.35f))
                sfxVoices.add(ActiveVoice(now + 1700, (sampleRate * 0.22f).toInt(), 1318.51f, 1318.51f, 0.28f, harmonics = 0.4f))
            }
            FarmSfx.COOK -> {
                sfxVoices.add(ActiveVoice(now, (sampleRate * 0.22f).toInt(), 380f, 420f, 0.18f, noiseMix = 0.72f))
                sfxVoices.add(ActiveVoice(now + 2600, (sampleRate * 0.14f).toInt(), 587.33f, 587.33f, 0.24f))
                sfxVoices.add(ActiveVoice(now + 4400, (sampleRate * 0.24f).toInt(), 880f, 880f, 0.28f))
            }
            FarmSfx.HEART -> {
                sfxVoices.add(ActiveVoice(now, (sampleRate * 0.15f).toInt(), 659.25f, 783.99f, 0.24f, harmonics = 0.2f))
                sfxVoices.add(ActiveVoice(now + 2400, (sampleRate * 0.24f).toInt(), 987.77f, 1046.5f, 0.24f, harmonics = 0.2f))
            }
            FarmSfx.ANIMAL -> {
                sfxVoices.add(ActiveVoice(now, (sampleRate * 0.18f).toInt(), 420f, 590f, 0.22f, harmonics = 0.45f))
            }
            FarmSfx.FESTIVAL -> {
                val notes = floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f)
                notes.forEachIndexed { i, freq ->
                    sfxVoices.add(ActiveVoice(now + i * 2400L, (sampleRate * 0.26f).toInt(), freq, freq, 0.24f, harmonics = 0.35f))
                }
            }
            FarmSfx.UI_TAP -> {
                sfxVoices.add(ActiveVoice(now, (sampleRate * 0.055f).toInt(), 660f, 740f, 0.14f))
            }
            FarmSfx.DOG_BARK -> {
                sfxVoices.add(ActiveVoice(now, (sampleRate * 0.09f).toInt(), 360f, 640f, 0.28f, noiseMix = 0.15f, harmonics = 0.45f))
                sfxVoices.add(ActiveVoice(now + 2400, (sampleRate * 0.11f).toInt(), 420f, 720f, 0.28f, noiseMix = 0.12f, harmonics = 0.45f))
            }
            FarmSfx.CRAFT -> {
                sfxVoices.add(ActiveVoice(now, (sampleRate * 0.11f).toInt(), 520f, 690f, 0.24f, noiseMix = 0.25f, harmonics = 0.35f))
                sfxVoices.add(ActiveVoice(now + 2100, (sampleRate * 0.16f).toInt(), 783.99f, 1046.5f, 0.26f, harmonics = 0.40f))
            }
        }
        // Keep active SFX list bounded
        while (sfxVoices.size > 16) {
            sfxVoices.removeAt(0)
        }
    }

    fun release() {
        isRunning.set(false)
        try {
            workerThread?.interrupt()
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        } catch (_: Exception) {
        } finally {
            audioTrack = null
            workerThread = null
        }
    }

    private fun runAudioLoop() {
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            audioTrack = track
            track.play()

            val chunkSize = 1024
            val buffer = ShortArray(chunkSize)
            var rainLp = 0f

            // Cozy Harvest Moon pastoral pentatonic melodies per season (Hz)
            val springMelody = floatArrayOf(523.25f, 587.33f, 659.25f, 783.99f, 659.25f, 587.33f, 523.25f, 440.00f, 523.25f, 659.25f, 880.00f, 783.99f, 659.25f, 587.33f, 523.25f, 392.00f)
            val summerMelody = floatArrayOf(587.33f, 739.99f, 880.00f, 783.99f, 659.25f, 587.33f, 739.99f, 659.25f, 587.33f, 493.88f, 587.33f, 739.99f, 987.77f, 880.00f, 739.99f, 587.33f)
            val autumnMelody = floatArrayOf(440.00f, 523.25f, 587.33f, 659.25f, 587.33f, 523.25f, 440.00f, 349.23f, 392.00f, 440.00f, 523.25f, 440.00f, 392.00f, 329.63f, 293.66f, 392.00f)
            val rainMelody = floatArrayOf(392.00f, 493.88f, 587.33f, 659.25f, 587.33f, 493.88f, 440.00f, 392.00f, 329.63f, 392.00f, 493.88f, 440.00f, 392.00f, 329.63f, 293.66f, 329.63f)
            val winterMelody = floatArrayOf(659.25f, 783.99f, 987.77f, 783.99f, 659.25f, 587.33f, 523.25f, 587.33f, 659.25f, 783.99f, 880.00f, 783.99f, 659.25f, 523.25f, 493.88f, 523.25f)

            val springBass = floatArrayOf(130.81f, 164.81f, 196.00f, 174.61f)
            val autumnBass = floatArrayOf(146.83f, 130.81f, 116.54f, 130.81f)

            while (isRunning.get()) {
                if (isPaused.get() || isMuted.get()) {
                    Thread.sleep(60L)
                    continue
                }

                val season = currentSeason
                val weather = currentWeather
                val melody = when (season) {
                    Season.SEMI -> springMelody
                    Season.PANAS -> summerMelody
                    Season.GUGUR -> autumnMelody
                    Season.HUJAN -> rainMelody
                    Season.DINGIN -> winterMelody
                }
                val bassLine = if (season == Season.GUGUR || season == Season.HUJAN) autumnBass else springBass
                val noteSamples = when (season) {
                    Season.PANAS -> (sampleRate * 0.44f).toInt()
                    Season.HUJAN, Season.DINGIN -> (sampleRate * 0.62f).toInt()
                    else -> (sampleRate * 0.52f).toInt()
                }
                val rainLevel = when (weather) {
                    WeatherType.BADAI -> 0.085f
                    WeatherType.HUJAN -> 0.052f
                    WeatherType.BERANGIN -> 0.022f
                    else -> 0f
                }

                val voicesSnapshot = sfxVoices.toList()
                val startCur = sampleCursor

                for (i in 0 until chunkSize) {
                    val sIdx = startCur + i
                    val tSec = sIdx.toFloat() / sampleRate

                    // 1. Soft plucked acoustic-kalimba BGM melody
                    val stepIdx = ((sIdx / noteSamples) % melody.size).toInt()
                    val posInNote = (sIdx % noteSamples).toFloat() / noteSamples
                    val env = if (posInNote < 0.03f) posInNote / 0.03f else exp(-posInNote * 4.2f)
                    val mFreq = melody[stepIdx]
                    val melodyWave = (sin(2.0 * PI * mFreq * tSec) + 0.28 * sin(4.0 * PI * mFreq * tSec)).toFloat() * env * 0.095f

                    // 2. Warm mellow acoustic bass accompaniment
                    val bassIdx = ((sIdx / (noteSamples * 4)) % bassLine.size).toInt()
                    val bassPos = (sIdx % (noteSamples * 4)).toFloat() / (noteSamples * 4)
                    val bassEnv = exp(-bassPos * 2.2f)
                    val bFreq = bassLine[bassIdx]
                    val bassWave = sin(2.0 * PI * bFreq * tSec).toFloat() * bassEnv * 0.075f

                    var mix = melodyWave + bassWave

                    // 3. Gentle weather rain / wind breeze filter
                    if (rainLevel > 0f) {
                        val white = Random.nextFloat() * 2f - 1f
                        rainLp += (white - rainLp) * 0.14f
                        mix += rainLp * rainLevel
                    }

                    // 4. Mix active zero-latency SFX voices
                    for (v in voicesSnapshot) {
                        val rel = sIdx - v.startSample
                        if (rel in 0 until v.durationSamples) {
                            val frac = rel.toFloat() / v.durationSamples
                            val vEnv = (1f - frac) * (1f - frac)
                            val freq = v.freqStart + (v.freqEnd - v.freqStart) * frac
                            val tone = (sin(2.0 * PI * freq * (rel.toFloat() / sampleRate)) +
                                v.harmonics * sin(4.0 * PI * freq * (rel.toFloat() / sampleRate))).toFloat()
                            val noise = if (v.noiseMix > 0f) (Random.nextFloat() * 2f - 1f) * v.noiseMix else 0f
                            mix += (tone * (1f - v.noiseMix * 0.5f) + noise) * vEnv * v.amplitude
                        }
                    }

                    val clamped = mix.coerceIn(-0.92f, 0.92f)
                    buffer[i] = (clamped * 32767f).toInt().toShort()
                }

                sampleCursor = startCur + chunkSize
                // Prune finished SFX voices
                sfxVoices.removeAll { startCur + chunkSize > it.startSample + it.durationSamples }

                track.write(buffer, 0, chunkSize)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Audio engine stopped gracefully: ${e.message}")
        }
    }

    private companion object {
        const val TAG = "FarmAudioEngine"
    }
}
