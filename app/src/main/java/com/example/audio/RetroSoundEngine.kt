package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Lightweight procedural 8-bit/cozy chime synthesizer using Android AudioTrack.
 * Generates soft triangle/sine tones with gentle attack-decay envelopes so the game
 * has charming tactile audio with zero bundled binary audio overhead.
 */
class RetroSoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile
    var enabled: Boolean = true

    fun playJump() {
        if (!enabled) return
        playSweep(startHz = 320.0, endHz = 640.0, durationMs = 110, volume = 0.22f)
    }

    fun playCoin() {
        if (!enabled) return
        playSequence(
            listOf(
                Note(987.77, 65, 0.22f),  // B5
                Note(1318.51, 140, 0.24f), // E6
            )
        )
    }

    fun playTaskComplete() {
        if (!enabled) return
        playSequence(
            listOf(
                Note(523.25, 75, 0.20f),  // C5
                Note(659.25, 75, 0.22f),  // E5
                Note(783.99, 130, 0.24f), // G5
            )
        )
    }

    fun playTaskUncheck() {
        if (!enabled) return
        playSequence(
            listOf(
                Note(440.0, 60, 0.14f),
                Note(349.23, 80, 0.12f),
            )
        )
    }

    fun playBonusUnlock() {
        if (!enabled) return
        playSequence(
            listOf(
                Note(523.25, 70, 0.22f),
                Note(659.25, 70, 0.22f),
                Note(783.99, 70, 0.24f),
                Note(1046.50, 210, 0.28f),
            )
        )
    }

    fun playVictory() {
        if (!enabled) return
        playSequence(
            listOf(
                Note(523.25, 90, 0.24f),
                Note(659.25, 90, 0.24f),
                Note(783.99, 90, 0.25f),
                Note(1046.50, 120, 0.28f),
                Note(783.99, 80, 0.22f),
                Note(1046.50, 280, 0.30f),
            )
        )
    }

    fun playSoftStep() {
        if (!enabled) return
        playSweep(startHz = 180.0, endHz = 110.0, durationMs = 45, volume = 0.09f)
    }

    private data class Note(val hz: Double, val durationMs: Int, val volume: Float)

    private fun playSweep(startHz: Double, endHz: Double, durationMs: Int, volume: Float) {
        scope.launch {
            runCatching {
                val sampleCount = (SAMPLE_RATE * durationMs / 1000).coerceAtLeast(1)
                val samples = ShortArray(sampleCount)
                var phase = 0.0
                for (i in 0 until sampleCount) {
                    val t = i.toDouble() / sampleCount
                    val freq = startHz + (endHz - startHz) * t
                    phase += 2.0 * PI * freq / SAMPLE_RATE
                    val env = envelope(t)
                    val wave = softTriangle(phase)
                    samples[i] = (wave * env * volume * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                writePcm(samples)
            }
        }
    }

    private fun playSequence(notes: List<Note>) {
        scope.launch {
            runCatching {
                val totalSamples = notes.sumOf { (SAMPLE_RATE * it.durationMs / 1000).coerceAtLeast(1) }
                val samples = ShortArray(totalSamples)
                var offset = 0
                for (note in notes) {
                    val count = (SAMPLE_RATE * note.durationMs / 1000).coerceAtLeast(1)
                    var phase = 0.0
                    for (i in 0 until count) {
                        val t = i.toDouble() / count
                        phase += 2.0 * PI * note.hz / SAMPLE_RATE
                        val env = envelope(t)
                        val wave = softTriangle(phase) * 0.7 + sin(phase) * 0.3
                        samples[offset + i] = (wave * env * note.volume * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    }
                    offset += count
                }
                writePcm(samples)
            }
        }
    }

    private fun softTriangle(phase: Double): Double {
        val norm = ((phase / (2.0 * PI)) % 1.0 + 1.0) % 1.0
        return when {
            norm < 0.25 -> norm * 4.0
            norm < 0.75 -> 2.0 - norm * 4.0
            else -> norm * 4.0 - 4.0
        }
    }

    private fun envelope(t: Double): Double {
        val attack = 0.08
        return if (t < attack) t / attack else (1.0 - t) / (1.0 - attack)
    }

    private fun writePcm(samples: ShortArray) {
        val byteSize = samples.size * 2
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        val bufferSize = maxOf(byteSize, minBuf.coerceAtLeast(1024))
        val track = AudioTrack.Builder()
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
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(bufferSize)
            .build()
        try {
            track.write(samples, 0, samples.size)
            track.play()
            val sleepMs = (samples.size * 1000L / SAMPLE_RATE) + 35L
            Thread.sleep(sleepMs)
        } finally {
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }

    private companion object {
        const val SAMPLE_RATE = 22050
    }
}
