package com.pixellaw.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Tiny zero-asset procedural retro 8-bit sound synthesizer using AudioTrack.
 */
object SoundFx {
    var muted: Boolean = false
    private const val SAMPLE_RATE = 16000

    private fun playTone(
        startFreq: Float,
        endFreq: Float = startFreq,
        durationMs: Int = 90,
        volume: Float = 0.22f,
        noiseMix: Float = 0f,
        square: Boolean = true
    ) {
        if (muted) return
        val count = (SAMPLE_RATE * durationMs / 1000).coerceAtLeast(16)
        thread(isDaemon = true) {
            try {
                val pcm = ShortArray(count)
                var phase = 0.0
                for (i in 0 until count) {
                    val t = i.toFloat() / count
                    val env = (1f - t) * (1f - t * 0.2f)
                    val freq = startFreq + (endFreq - startFreq) * t
                    phase += 2.0 * PI * freq / SAMPLE_RATE
                    val wave = if (square) {
                        if (sin(phase) >= 0) 1f else -1f
                    } else {
                        sin(phase).toFloat()
                    }
                    val n = (Random.nextFloat() * 2f - 1f) * noiseMix
                    val sample = (wave * (1f - noiseMix) + n) * env * volume
                    pcm[i] = (sample.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
                }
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
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep(durationMs.toLong() + 30L)
                track.stop()
                track.release()
            } catch (_: Throwable) {
                // Ignore audio hiccups on devices without audio output
            }
        }
    }

    fun shoot() = playTone(460f, 110f, 75, 0.22f, noiseMix = 0.55f)
    fun silenced() = playTone(260f, 95f, 45, 0.14f, noiseMix = 0.7f)
    fun slash() = playTone(700f, 220f, 65, 0.16f, noiseMix = 0.35f)
    fun mine() = playTone(920f, 480f, 55, 0.15f, noiseMix = 0.25f)
    fun coin() = playTone(880f, 1320f, 110, 0.18f, square = false)
    fun alert() = playTone(680f, 980f, 140, 0.20f)
    fun siren() = playTone(640f, 880f, 180, 0.14f, square = false)
    fun glassCrack() = playTone(1800f, 380f, 120, 0.25f, noiseMix = 0.75f)
    fun glassShatter() = playTone(2200f, 180f, 220, 0.28f, noiseMix = 0.85f)
    fun karenIgnore() = playTone(520f, 340f, 120, 0.14f)
    fun explosion() = playTone(140f, 38f, 280, 0.30f, noiseMix = 0.8f)
    fun victory() = playTone(523f, 1046f, 260, 0.24f, square = false)
}
