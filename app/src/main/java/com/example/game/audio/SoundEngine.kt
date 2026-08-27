package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Procedural 8-Bit Retro Sound Synthesizer.
 * Generates classic NES / arcade sound effects and chiptune music in real-time
 * without needing external large sound files.
 */
object SoundEngine {
    private const val SAMPLE_RATE = 22050
    private var isMuted = false
    private val scope = CoroutineScope(Dispatchers.Default)
    private var bgmJob: Job? = null

    fun setMuted(muted: Boolean) {
        isMuted = muted
        if (muted) {
            stopBgm()
        }
    }

    fun isMuted(): Boolean = isMuted

    fun toggleMute(): Boolean {
        isMuted = !isMuted
        if (isMuted) stopBgm()
        return isMuted
    }

    /**
     * Classic Mario Jump sound (Square wave pitch slide upwards: ~180Hz -> ~650Hz).
     */
    fun playJump(isSuper: Boolean = false) {
        if (isMuted) return
        scope.launch {
            val durationMs = if (isSuper) 220 else 180
            val startFreq = if (isSuper) 220.0 else 180.0
            val endFreq = if (isSuper) 780.0 else 620.0
            playSweepTone(startFreq, endFreq, durationMs, Waveform.SQUARE, 0.45f)
        }
    }

    /**
     * Coin collection chime (B5 -> E6 high pure square wave chime).
     */
    fun playCoin() {
        if (isMuted) return
        scope.launch {
            playTone(987.77, 80, Waveform.SQUARE, 0.5f) // B5
            playTone(1318.51, 300, Waveform.SQUARE, 0.5f) // E6
        }
    }

    /**
     * Power-up mushroom / star collection arpeggio.
     */
    fun playPowerUp() {
        if (isMuted) return
        scope.launch {
            val notes = doubleArrayOf(330.0, 392.0, 659.0, 523.0, 587.0, 784.0, 880.0, 1046.5)
            for (freq in notes) {
                playTone(freq, 45, Waveform.SQUARE, 0.4f)
            }
        }
    }

    /**
     * Power-down or damage sound.
     */
    fun playPowerDown() {
        if (isMuted) return
        scope.launch {
            val notes = doubleArrayOf(659.0, 587.0, 523.0, 440.0, 392.0, 330.0)
            for (freq in notes) {
                playTone(freq, 40, Waveform.TRIANGLE, 0.45f)
            }
        }
    }

    /**
     * Stomp enemy (short snappy bass drop).
     */
    fun playStomp() {
        if (isMuted) return
        scope.launch {
            playSweepTone(400.0, 90.0, 90, Waveform.TRIANGLE, 0.6f)
        }
    }

    /**
     * Brick break / bump sound.
     */
    fun playBump() {
        if (isMuted) return
        scope.launch {
            playSweepTone(140.0, 60.0, 100, Waveform.NOISE, 0.5f)
        }
    }

    fun playBreakBlock() {
        if (isMuted) return
        scope.launch {
            playSweepTone(350.0, 80.0, 130, Waveform.NOISE, 0.6f)
        }
    }

    /**
     * Warp pipe descent / exit sound.
     */
    fun playPipe() {
        if (isMuted) return
        scope.launch {
            for (i in 0 until 4) {
                playTone(180.0, 35, Waveform.SQUARE, 0.4f)
                playTone(120.0, 35, Waveform.SQUARE, 0.4f)
            }
        }
    }

    /**
     * Fireball throw sound.
     */
    fun playFireball() {
        if (isMuted) return
        scope.launch {
            playSweepTone(800.0, 200.0, 60, Waveform.NOISE, 0.4f)
        }
    }

    /**
     * Shell kick sound.
     */
    fun playKick() {
        if (isMuted) return
        scope.launch {
            playSweepTone(500.0, 120.0, 80, Waveform.SQUARE, 0.5f)
        }
    }

    /**
     * Stage clear fanfare.
     */
    fun playStageClear() {
        if (isMuted) return
        scope.launch {
            val melody = listOf(
                Pair(523.25, 120), // C5
                Pair(659.25, 120), // E5
                Pair(783.99, 120), // G5
                Pair(1046.50, 180), // C6
                Pair(783.99, 120), // G5
                Pair(1046.50, 400) // C6
            )
            for ((freq, dur) in melody) {
                playTone(freq, dur, Waveform.SQUARE, 0.5f)
                delay(15)
            }
        }
    }

    /**
     * Player death fanfare.
     */
    fun playPlayerDeath() {
        if (isMuted) return
        scope.launch {
            val deathTones = listOf(
                Pair(500.0, 100),
                Pair(400.0, 100),
                Pair(350.0, 100),
                Pair(250.0, 150),
                Pair(200.0, 250)
            )
            for ((freq, dur) in deathTones) {
                playTone(freq, dur, Waveform.SQUARE, 0.5f)
                delay(20)
            }
        }
    }

    /**
     * Background retro chiptune melody loop.
     */
    fun startBgm(stageType: String = "overworld") {
        if (isMuted) return
        stopBgm()
        bgmJob = scope.launch {
            val notes = when (stageType) {
                "underground" -> listOf(
                    Pair(164.81, 100), Pair(329.63, 100), Pair(155.56, 100), Pair(311.13, 100),
                    Pair(146.83, 100), Pair(293.66, 100), Pair(138.59, 100), Pair(277.18, 100)
                )
                "castle" -> listOf(
                    Pair(220.0, 120), Pair(207.65, 120), Pair(196.0, 120), Pair(185.0, 120),
                    Pair(174.61, 160), Pair(220.0, 160), Pair(164.81, 240)
                )
                else -> listOf(
                    // Classic upbeat retro overworld theme motif
                    Pair(659.25, 120), Pair(659.25, 120), Pair(0.0, 120), Pair(659.25, 120),
                    Pair(0.0, 120), Pair(523.25, 120), Pair(659.25, 150), Pair(783.99, 250),
                    Pair(0.0, 180), Pair(392.00, 250), Pair(0.0, 200),
                    Pair(523.25, 180), Pair(0.0, 80), Pair(392.00, 180), Pair(0.0, 80),
                    Pair(329.63, 180), Pair(0.0, 80), Pair(440.00, 150), Pair(493.88, 150),
                    Pair(466.16, 120), Pair(440.00, 180), Pair(392.00, 120), Pair(659.25, 150),
                    Pair(783.99, 150), Pair(880.00, 180), Pair(698.46, 120), Pair(783.99, 150)
                )
            }

            while (isActive && !isMuted) {
                for ((freq, dur) in notes) {
                    if (!isActive || isMuted) break
                    if (freq > 10.0) {
                        playTone(freq, dur, Waveform.SQUARE, 0.18f)
                    } else {
                        delay(dur.toLong())
                    }
                    delay(25)
                }
                delay(300)
            }
        }
    }

    fun stopBgm() {
        bgmJob?.cancel()
        bgmJob = null
    }

    private enum class Waveform { SQUARE, TRIANGLE, NOISE }

    private fun playTone(freq: Double, durationMs: Int, wave: Waveform, volume: Float) {
        val numSamples = (SAMPLE_RATE * (durationMs / 1000.0)).toInt().coerceAtLeast(1)
        val samples = ShortArray(numSamples)
        var phase = 0.0
        val phaseInc = 2.0 * PI * freq / SAMPLE_RATE

        for (i in 0 until numSamples) {
            val env = when {
                i < numSamples * 0.1 -> i / (numSamples * 0.1)
                i > numSamples * 0.8 -> (numSamples - i) / (numSamples * 0.2)
                else -> 1.0
            }
            val sampleVal = when (wave) {
                Waveform.SQUARE -> if (sin(phase) >= 0) 1.0 else -1.0
                Waveform.TRIANGLE -> (2.0 / PI) * kotlin.math.asin(sin(phase))
                Waveform.NOISE -> (Math.random() * 2.0 - 1.0)
            }
            samples[i] = (sampleVal * env * volume * Short.MAX_VALUE).toInt().toShort()
            phase = (phase + phaseInc) % (2.0 * PI)
        }
        writeToAudioTrack(samples)
    }

    private fun playSweepTone(startFreq: Double, endFreq: Double, durationMs: Int, wave: Waveform, volume: Float) {
        val numSamples = (SAMPLE_RATE * (durationMs / 1000.0)).toInt().coerceAtLeast(1)
        val samples = ShortArray(numSamples)
        var phase = 0.0

        for (i in 0 until numSamples) {
            val progress = i.toDouble() / numSamples
            val curFreq = startFreq + (endFreq - startFreq) * progress
            val phaseInc = 2.0 * PI * curFreq / SAMPLE_RATE

            val env = when {
                i < numSamples * 0.05 -> i / (numSamples * 0.05)
                i > numSamples * 0.7 -> (numSamples - i) / (numSamples * 0.3)
                else -> 1.0
            }
            val sampleVal = when (wave) {
                Waveform.SQUARE -> if (sin(phase) >= 0) 1.0 else -1.0
                Waveform.TRIANGLE -> (2.0 / PI) * kotlin.math.asin(sin(phase))
                Waveform.NOISE -> (Math.random() * 2.0 - 1.0)
            }
            samples[i] = (sampleVal * env * volume * Short.MAX_VALUE).toInt().toShort()
            phase = (phase + phaseInc) % (2.0 * PI)
        }
        writeToAudioTrack(samples)
    }

    private fun writeToAudioTrack(samples: ShortArray) {
        var track: AudioTrack? = null
        try {
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((samples.size * 1000L / SAMPLE_RATE) + 10)
        } catch (_: Exception) {
            // Ignored on audio interrupted
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Exception) {}
        }
    }
}
