package com.tinypalette.app.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.content.ContextCompat
import com.tinypalette.app.core.canvas.ToolType
import com.tinypalette.app.core.theme.WorldType
import com.tinypalette.app.data.pets.PetType
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.random.Random

/** What each animal says when it is tapped. */
fun PetType.voice(): Sfx = when (this) {
    PetType.DOG -> Sfx.BARK
    PetType.CAT -> Sfx.MEOW
    PetType.BIRD -> Sfx.TWEET
    PetType.BUNNY -> Sfx.SQUEAK
    PetType.FISH -> Sfx.BUBBLE
    PetType.ALIEN -> Sfx.BOOP
}

/** What the animal "says" in its speech bubble. */
fun PetType.words(): String = when (this) {
    PetType.DOG -> "Woof woof!"
    PetType.CAT -> "Meow!"
    PetType.BIRD -> "Tweet tweet!"
    PetType.BUNNY -> "Squeak!"
    PetType.FISH -> "Blub blub!"
    PetType.ALIEN -> "Boop beep!"
}

/**
 * All sound and vibration in one place. Effects use a [SoundPool] (low latency, overlapping), the
 * background tune is one looping [AudioTrack] per world. Everything is synthesised on-device (SPEC O-2).
 * One switch ([enabled]) mutes sound, music and vibration together.
 */
object GameAudio {
    private const val MUSIC_VOLUME = 0.7f
    private const val SFX_VOLUME = 1.0f

    @Volatile
    var enabled: Boolean = true
        private set

    private var pool: SoundPool? = null
    private val ids = ConcurrentHashMap<Sfx, Int>()
    private val loadedIds = ConcurrentHashMap.newKeySet<Int>()
    private var vibrator: Vibrator? = null
    private val musicWorker = Executors.newSingleThreadExecutor { r -> Thread(r, "tp-music").apply { isDaemon = true } }
    private val sfxWorker = Executors.newSingleThreadExecutor { r -> Thread(r, "tp-sfx").apply { isDaemon = true } }

    // Music state is touched only on [musicWorker], except [wantedWorld].
    @Volatile
    private var wantedWorld: WorldType? = null
    private var track: AudioTrack? = null
    private var trackWorld: WorldType? = null
    private val songs = HashMap<WorldType, ShortArray>()

    private val lastMove = ConcurrentHashMap<ToolType, Long>()
    private var sparkleIdx = 0
    private val rnd = Random(7)

    fun init(context: Context, soundOn: Boolean) {
        enabled = soundOn
        val app = context.applicationContext
        vibrator = ContextCompat.getSystemService(app, Vibrator::class.java)?.takeIf { it.hasVibrator() }
        val sp = SoundPool.Builder()
            .setMaxStreams(10)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .build()
        sp.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) loadedIds.add(sampleId)
        }
        pool = sp
        sfxWorker.execute {
            val dir = File(app.cacheDir, "sfx").apply { mkdirs() }
            for (s in Sfx.entries) {
                runCatching {
                    val f = File(dir, "${s.name}.wav")
                    if (!f.exists() || f.length() == 0L) {
                        f.writeBytes(Wav.encode(SfxSynth.render(s)))
                    }
                    val sampleId = sp.load(f.absolutePath, 1)
                    if (sampleId > 0) ids[s] = sampleId
                }
            }
        }
    }

    fun setEnabled(on: Boolean) {
        enabled = on
        if (!on) vibrator?.cancel()
        musicWorker.execute { applyMusic() }
    }

    // ---- effects -------------------------------------------------------------------------

    fun play(sfx: Sfx, volume: Float = SFX_VOLUME, varyPitch: Boolean = true) {
        if (!enabled) return
        val id = ids[sfx] ?: return
        val sp = pool ?: return
        val rate = if (varyPitch) 0.94f + rnd.nextFloat() * 0.12f else 1f
        val vol = volume.coerceIn(0f, 1f)
        sp.play(id, vol, vol, 1, 0, rate)
    }

    private fun buzz(ms: Long, amplitude: Int) {
        if (!enabled) return
        val v = vibrator ?: return
        runCatching {
            v.vibrate(
                if (v.hasAmplitudeControl()) VibrationEffect.createOneShot(ms, amplitude.coerceIn(1, 255))
                else VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        }
    }

    private fun pattern(vararg timings: Long) {
        if (!enabled) return
        runCatching { vibrator?.vibrate(VibrationEffect.createWaveform(timings, -1)) }
    }

    /** A finger lands with [tool]: a sound and a little shake that suit the tool. */
    fun toolDown(tool: ToolType) {
        when (tool) {
            ToolType.PENCIL -> { play(Sfx.PENCIL); buzz(8, 40) }
            ToolType.CRAYON -> { play(Sfx.CRAYON); buzz(12, 60) }
            ToolType.MARKER -> { play(Sfx.MARKER); buzz(10, 50) }
            ToolType.BRUSH -> { play(Sfx.BRUSH); buzz(14, 45) }
            ToolType.SPARKLE -> { playSparkle(); buzz(10, 60) }
            ToolType.STAMP -> { play(Sfx.STAMP); buzz(35, 190) }
            ToolType.BUCKET_FILL -> { play(Sfx.BUCKET); pattern(0, 25, 35, 40, 35, 60) }
            ToolType.ERASER -> { play(Sfx.ERASER); buzz(8, 40) }
        }
        lastMove[tool] = SystemClock.elapsedRealtime()
    }

    /** The finger moves while painting. Throttled, so a long stroke is a gentle texture, not a buzz. */
    fun toolMove(tool: ToolType) {
        val gap = when (tool) {
            ToolType.PENCIL -> 95L
            ToolType.CRAYON -> 115L
            ToolType.MARKER -> 125L
            ToolType.BRUSH -> 160L
            ToolType.SPARKLE -> 120L
            ToolType.ERASER -> 135L
            else -> return
        }
        val now = SystemClock.elapsedRealtime()
        if (now - (lastMove[tool] ?: 0L) < gap) return
        lastMove[tool] = now
        if (tool == ToolType.SPARKLE) playSparkle() else play(
            when (tool) {
                ToolType.PENCIL -> Sfx.PENCIL
                ToolType.CRAYON -> Sfx.CRAYON
                ToolType.MARKER -> Sfx.MARKER
                ToolType.BRUSH -> Sfx.BRUSH
                else -> Sfx.ERASER
            },
            volume = 0.6f
        )
        buzz(5, 25)
    }

    private fun playSparkle() {
        sparkleIdx = (sparkleIdx + 1 + rnd.nextInt(2)) % Sfx.SPARKLES.size
        play(Sfx.SPARKLES[sparkleIdx], varyPitch = false)
    }

    fun cheer() {
        play(Sfx.CHEER, varyPitch = false)
        pattern(0, 40, 50, 40, 50, 90)
    }

    fun tap() {
        play(Sfx.TAP, volume = 0.5f)
    }

    fun animal(pet: PetType) {
        play(pet.voice(), volume = 1f)
        pattern(0, 30, 40, 55)
    }

    // ---- music ---------------------------------------------------------------------------

    /** Plays [world]'s tune on a loop, or silence when null (screen locked, app in the background). */
    fun setMusic(world: WorldType?) {
        wantedWorld = world
        musicWorker.execute { applyMusic() }
    }

    private fun applyMusic() {
        val want = if (enabled) wantedWorld else null
        if (want == trackWorld) return
        track?.let { old -> fade(old, MUSIC_VOLUME, 0f, 250); runCatching { old.stop() }; old.release() }
        track = null
        trackWorld = null
        if (want == null) return

        val pcm = songs.getOrPut(want) { MusicSynth.render(want) }
        if (want != (if (enabled) wantedWorld else null)) return // changed while we were composing
        val t = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
        }.getOrNull() ?: return
        t.write(pcm, 0, pcm.size)
        t.setLoopPoints(0, pcm.size, -1)
        t.setVolume(0f)
        t.play()
        track = t
        trackWorld = want
        fade(t, 0f, MUSIC_VOLUME, 700)
    }

    private fun fade(t: AudioTrack, from: Float, to: Float, ms: Int) {
        val steps = 12
        for (i in 1..steps) {
            runCatching { t.setVolume(from + (to - from) * i / steps) }
            Thread.sleep((ms / steps).toLong())
        }
    }
}
