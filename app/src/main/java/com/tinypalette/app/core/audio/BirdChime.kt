package com.tinypalette.app.core.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.SystemClock
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin

/**
 * Birdsong made from maths, so there is no sound file and no network (SPEC N-1).
 * Three rising "tweets", a trilling warble and two falling notes, about 1.5 seconds long.
 */
object BirdSynth {
    const val SAMPLE_RATE = 22_050
    private const val SECONDS = 1.5
    private const val PEAK = 0.8

    private class Chirp(
        val start: Double, val dur: Double, val f0: Double, val f1: Double,
        val vibHz: Double = 0.0, val vibDepth: Double = 0.0, val gain: Double = 1.0
    )

    private val chirps = listOf(
        Chirp(0.00, 0.13, 2700.0, 3700.0),
        Chirp(0.20, 0.13, 2800.0, 3800.0),
        Chirp(0.40, 0.13, 2900.0, 3900.0),
        Chirp(0.66, 0.38, 3300.0, 3300.0, vibHz = 22.0, vibDepth = 450.0, gain = 0.9),
        Chirp(1.12, 0.12, 4000.0, 2900.0, gain = 0.8),
        Chirp(1.28, 0.12, 3900.0, 2800.0, gain = 0.7)
    )

    fun render(): ShortArray {
        val n = (SAMPLE_RATE * SECONDS).toInt()
        val mix = DoubleArray(n)
        for (c in chirps) {
            val first = (c.start * SAMPLE_RATE).toInt()
            val len = (c.dur * SAMPLE_RATE).toInt()
            var phase = 0.0
            for (i in 0 until len) {
                val at = first + i
                if (at >= n) break
                val x = i.toDouble() / len
                val t = i.toDouble() / SAMPLE_RATE
                val freq = c.f0 + (c.f1 - c.f0) * x + c.vibDepth * sin(2 * PI * c.vibHz * t)
                phase += 2 * PI * freq / SAMPLE_RATE
                val envelope = sin(PI * x).pow(1.5) // soft in, soft out: no clicks
                mix[at] += (sin(phase) + 0.25 * sin(2 * phase)) * envelope * c.gain
            }
        }
        val top = mix.maxOf { abs(it) }.coerceAtLeast(1e-9)
        return ShortArray(n) { (mix[it] / top * PEAK * Short.MAX_VALUE).toInt().toShort() }
    }
}

/** Plays the chime on the notification stream, so the tablet's volume and silent mode apply (N-2). */
object BirdChime {
    @Volatile
    private var lastPlayedAt = -DEBOUNCE_MS

    fun play() {
        val now = SystemClock.elapsedRealtime()
        if (now - lastPlayedAt < DEBOUNCE_MS) return
        lastPlayedAt = now
        Thread({ runCatching { playBlocking() } }, "bird-chime").apply { isDaemon = true }.start()
    }

    private fun playBlocking() {
        val pcm = BirdSynth.render()
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(BirdSynth.SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(pcm.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(1_700)
        } finally {
            track.release()
        }
    }

    private const val DEBOUNCE_MS = 8_000L
}
