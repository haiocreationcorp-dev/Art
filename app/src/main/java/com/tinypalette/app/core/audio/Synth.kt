package com.tinypalette.app.core.audio

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/** Everything you hear is made from maths: no sound files, no network (SPEC O-2). */
internal const val RATE = 22_050

internal typealias Partials = List<Pair<Double, Double>>

internal val SINE: Partials = listOf(1.0 to 1.0)
internal val SOFT: Partials = listOf(1.0 to 1.0, 2.0 to 0.25)
internal val TRI: Partials = listOf(1.0 to 1.0, 3.0 to 0.11, 5.0 to 0.04)
internal val BELL: Partials = listOf(1.0 to 1.0, 2.76 to 0.35, 5.4 to 0.15)
internal val BUZZ: Partials = listOf(1.0 to 1.0, 2.0 to 0.7, 3.0 to 0.5, 4.0 to 0.3, 5.0 to 0.2)
internal val NASAL: Partials = listOf(1.0 to 1.0, 2.0 to 0.5, 3.0 to 0.35, 4.0 to 0.2)

private const val RELEASE = 0.012

/** A mono buffer that voices and noise bursts are added into. [loop] lets tails wrap round to the start. */
internal class Mix(seconds: Double, private val loop: Boolean = false) {
    val n = (RATE * seconds).toInt().coerceAtLeast(1)
    private val d = DoubleArray(n)

    private fun envelope(t: Double, dur: Double, attack: Double, tau: Double): Double {
        val a = if (t < attack) t / attack else 1.0
        val r = ((dur - t) / RELEASE).coerceIn(0.0, 1.0)
        return a * exp(-t / tau) * r
    }

    /** A pitched voice whose frequency follows [freq] over x = 0..1 of its duration. */
    fun voice(
        start: Double, dur: Double, gain: Double = 1.0, attack: Double = 0.008, tau: Double = dur / 3,
        partials: Partials = SINE, freq: (Double) -> Double
    ) {
        val first = (start * RATE).toInt()
        val len = (dur * RATE).toInt()
        var phase = 0.0
        for (i in 0 until len) {
            val at = first + i
            if (!loop && at >= n) break
            val x = i.toDouble() / len
            phase += 2 * PI * freq(x) / RATE
            var s = 0.0
            for ((m, g) in partials) s += g * sin(m * phase)
            d[at % n] += s * envelope(i.toDouble() / RATE, dur, attack, tau) * gain
        }
    }

    fun tone(
        start: Double, dur: Double, f0: Double, f1: Double = f0, gain: Double = 1.0, attack: Double = 0.008,
        tau: Double = dur / 3, partials: Partials = SINE
    ) = voice(start, dur, gain, attack, tau, partials) { f0 + (f1 - f0) * it }

    /** Noise burst. [dark] 0..0.95 smooths it (higher = duller); [bright] keeps only the hiss. */
    fun noise(
        start: Double, dur: Double, gain: Double = 1.0, dark: Double = 0.0, bright: Boolean = false,
        attack: Double = 0.004, tau: Double = dur / 3, rnd: Random = Random(1)
    ) {
        val first = (start * RATE).toInt()
        val len = (dur * RATE).toInt()
        var y = 0.0
        for (i in 0 until len) {
            val at = first + i
            if (!loop && at >= n) break
            val x = rnd.nextDouble() * 2 - 1
            y += (1 - dark) * (x - y)
            d[at % n] += (if (bright) x - y else y) * envelope(i.toDouble() / RATE, dur, attack, tau) * gain
        }
    }

    /** Two soft repeats ([delay] seconds apart) that wrap round, so a looped song keeps its tail. */
    fun echo(delay: Double, level: Double) {
        val dl = (delay * RATE).toInt().coerceIn(1, n - 1)
        val dry = d.copyOf()
        for (i in 0 until n) {
            d[(i + dl) % n] += dry[i] * level
            d[(i + 2 * dl) % n] += dry[i] * level * level
        }
    }

    fun lowpass(alpha: Double) {
        var y = 0.0
        for (i in 0 until n) { y += alpha * (d[i] - y); d[i] = y }
    }

    fun pcm(peak: Double): ShortArray {
        val top = d.maxOf { abs(it) }.coerceAtLeast(1e-9)
        return ShortArray(n) { (d[it] / top * peak * Short.MAX_VALUE).toInt().toShort() }
    }
}

/** Minimal 16-bit mono WAV wrapper, so [android.media.SoundPool] can load synthesised sounds. */
internal object Wav {
    fun encode(pcm: ShortArray, rate: Int = RATE): ByteArray {
        val data = pcm.size * 2
        val b = ByteBuffer.allocate(44 + data).order(ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray()).putInt(36 + data).put("WAVE".toByteArray())
        b.put("fmt ".toByteArray()).putInt(16).putShort(1).putShort(1).putInt(rate).putInt(rate * 2).putShort(2).putShort(16)
        b.put("data".toByteArray()).putInt(data)
        for (s in pcm) b.putShort(s)
        return b.array()
    }
}

/** Short effects: tool sounds, button tap, celebration and the animal voices. */
enum class Sfx(val seconds: Double, val peak: Double) {
    TAP(0.12, 0.35), PENCIL(0.1, 0.3), CRAYON(0.14, 0.35), MARKER(0.14, 0.3), BRUSH(0.26, 0.35),
    STAMP(0.2, 0.7), BUCKET(0.8, 0.7), ERASER(0.22, 0.3), CHEER(1.1, 0.7),
    SPARKLE_1(0.5, 0.45), SPARKLE_2(0.5, 0.45), SPARKLE_3(0.5, 0.45), SPARKLE_4(0.5, 0.45), SPARKLE_5(0.5, 0.45),
    BARK(0.55, 0.8), MEOW(0.7, 0.7), TWEET(0.55, 0.6), SQUEAK(0.3, 0.6), BUBBLE(0.55, 0.7), BOOP(0.7, 0.6),
    SELECT(0.38, 0.65);

    companion object {
        val SPARKLES = listOf(SPARKLE_1, SPARKLE_2, SPARKLE_3, SPARKLE_4, SPARKLE_5)
    }
}

object SfxSynth {
    private val SPARKLE_HZ = doubleArrayOf(1046.5, 1174.7, 1318.5, 1568.0, 1760.0)

    fun render(sfx: Sfx): ShortArray {
        val m = Mix(sfx.seconds)
        when (sfx) {
            Sfx.TAP -> m.tone(0.0, 0.08, 620.0, 880.0, attack = 0.003, tau = 0.03, partials = SOFT)
            Sfx.PENCIL -> m.noise(0.0, 0.08, dark = 0.35, bright = true, tau = 0.03)
            Sfx.CRAYON -> {
                m.noise(0.0, 0.11, dark = 0.7, tau = 0.045)
                m.tone(0.0, 0.1, 150.0, 120.0, gain = 0.4, tau = 0.05)
            }
            Sfx.MARKER -> {
                m.tone(0.0, 0.1, 880.0, 700.0, gain = 0.5, tau = 0.05, partials = SOFT)
                m.noise(0.0, 0.1, gain = 0.5, dark = 0.85, tau = 0.05)
            }
            Sfx.BRUSH -> m.noise(0.0, 0.22, dark = 0.9, attack = 0.05, tau = 0.08)
            Sfx.STAMP -> {
                m.tone(0.0, 0.14, 520.0, 170.0, tau = 0.05, partials = SOFT)
                m.noise(0.0, 0.02, gain = 0.5, dark = 0.3, tau = 0.01)
            }
            Sfx.BUCKET -> {
                m.tone(0.0, 0.12, 300.0, 700.0, tau = 0.06)
                m.tone(0.10, 0.12, 400.0, 900.0, tau = 0.06)
                m.tone(0.20, 0.12, 520.0, 1150.0, tau = 0.06)
                m.tone(0.34, 0.45, 2093.0, gain = 0.6, tau = 0.18, partials = BELL)
            }
            Sfx.ERASER -> {
                m.noise(0.0, 0.08, dark = 0.6, tau = 0.04)
                m.noise(0.1, 0.08, dark = 0.6, tau = 0.04)
            }
            Sfx.CHEER -> doubleArrayOf(523.3, 659.3, 784.0, 1046.5).forEachIndexed { i, hz ->
                m.tone(i * 0.12, 0.6, hz, tau = 0.3, partials = BELL)
            }
            Sfx.SPARKLE_1, Sfx.SPARKLE_2, Sfx.SPARKLE_3, Sfx.SPARKLE_4, Sfx.SPARKLE_5 ->
                m.tone(0.0, 0.45, SPARKLE_HZ[sfx.ordinal - Sfx.SPARKLE_1.ordinal], tau = 0.18, partials = BELL)
            Sfx.BARK -> {
                for (s in doubleArrayOf(0.0, 0.24)) {
                    m.voice(s, 0.16, attack = 0.005, tau = 0.08, partials = BUZZ) { 430.0 - 200.0 * it }
                    m.noise(s, 0.12, gain = 0.3, dark = 0.6, tau = 0.06)
                }
                m.lowpass(0.45)
            }
            Sfx.MEOW -> {
                m.voice(0.0, 0.6, attack = 0.07, tau = 0.45, partials = NASAL) { x ->
                    520.0 + 480.0 * sin(PI * x).pow(0.8) - 120.0 * x + 12.0 * sin(2 * PI * 4 * x)
                }
                m.lowpass(0.5)
            }
            Sfx.TWEET -> for (k in 0..2) {
                m.tone(k * 0.16, 0.1, 2700.0 + 100 * k, 3700.0 + 100 * k, attack = 0.01, tau = 0.06, partials = listOf(1.0 to 1.0, 2.0 to 0.25))
            }
            Sfx.SQUEAK -> {
                m.tone(0.0, 0.09, 1300.0, 1900.0, tau = 0.05, partials = SOFT)
                m.tone(0.13, 0.09, 1500.0, 2100.0, tau = 0.05, partials = SOFT)
            }
            Sfx.BUBBLE -> for (k in 0..2) m.tone(k * 0.15, 0.11, 330.0 + 60 * k, 850.0 + 100 * k, tau = 0.06)
            Sfx.BOOP -> {
                m.voice(0.0, 0.34, attack = 0.02, tau = 0.25, partials = listOf(1.0 to 1.0, 3.0 to 0.3)) { x ->
                    700.0 + 320.0 * sin(2 * PI * 3 * x)
                }
                m.tone(0.4, 0.12, 1250.0, tau = 0.08)
            }
            // Cheerful rising two-note chime: C5→E5 then G5→C6, bell timbre
            Sfx.SELECT -> {
                m.tone(0.0,  0.20, 523.3, 659.3, gain = 1.0, attack = 0.004, tau = 0.14, partials = BELL)
                m.tone(0.14, 0.24, 784.0, 1046.5, gain = 0.80, attack = 0.004, tau = 0.16, partials = BELL)
            }
        }
        return m.pcm(sfx.peak)
    }
}
