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
import com.tinypalette.app.R
import com.tinypalette.app.core.canvas.ToolType
import com.tinypalette.app.core.theme.WorldType
import com.tinypalette.app.data.pets.PetType
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.random.Random

/** What each animal says when it is tapped. */
fun PetType.voice(): Sfx = when (this) {
    PetType.SQUIRREL -> Sfx.SQUEAK
    PetType.DOG     -> Sfx.BARK
    PetType.CAT     -> Sfx.MEOW
    PetType.BIRD    -> Sfx.TWEET
    PetType.FISH    -> Sfx.BUBBLE
    PetType.FROG    -> Sfx.BOOP
    PetType.BUNNY   -> Sfx.SQUEAK
    PetType.LAMB    -> Sfx.SQUEAK
    PetType.HAMSTER -> Sfx.SQUEAK
    PetType.LION    -> Sfx.BARK
    PetType.DINO    -> Sfx.BOOP
    PetType.ALIEN   -> Sfx.BOOP
    PetType.PIG     -> Sfx.SQUEAK
}

/**
 * The real recorded voice clip (res/raw) each pet plays when tapped, or null for the two fantasy
 * pets with no real-world recording (fish "blub" and alien "boop"), which fall back to the
 * synthesised [voice]. Real clips are short CC0 / Public-Domain animal recordings (pig & frog are
 * CC-BY — see SOUND_CREDITS.md); the dino roar is the public-domain lion roar pitched down.
 */
fun PetType.voiceClip(): Int? = when (this) {
    PetType.DOG     -> R.raw.pet_dog
    PetType.CAT     -> R.raw.pet_cat
    PetType.BIRD    -> R.raw.pet_bird
    PetType.FROG    -> R.raw.pet_frog
    PetType.BUNNY   -> R.raw.pet_bunny
    PetType.LAMB    -> R.raw.pet_lamb
    PetType.HAMSTER -> R.raw.pet_hamster
    PetType.LION    -> R.raw.pet_lion
    PetType.DINO    -> R.raw.pet_dino
    PetType.PIG     -> R.raw.pet_pig
    PetType.FISH    -> null
    PetType.ALIEN   -> null
    PetType.SQUIRREL -> null   // uses synthesised SQUEAK
}

/** What the animal "says" in its speech bubble (each one unique). */
fun PetType.words(): String = when (this) {
    PetType.SQUIRREL -> "Chitter chitter!"
    PetType.DOG     -> "Woof woof!"
    PetType.CAT     -> "Meow!"
    PetType.BIRD    -> "Tweet tweet!"
    PetType.FISH    -> "Blub blub!"
    PetType.FROG    -> "Ribbit ribbit!"
    PetType.BUNNY   -> "Thumpity thump!"
    PetType.LAMB    -> "Baa baa!"
    PetType.HAMSTER -> "Nibble nibble!"
    PetType.LION    -> "Roarrr!"
    PetType.DINO    -> "Rawr rawr!"
    PetType.ALIEN   -> "Boop beep!"
    PetType.PIG     -> "Oink oink!"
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
    private val uiIds = ConcurrentHashMap<UiSfx, Int>()
    private val petIds = ConcurrentHashMap<PetType, Int>()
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
        // Cute UI icon sounds ship as compressed res/raw clips — just register them with the pool.
        for (u in UiSfx.entries) {
            runCatching { sp.load(app, u.resId, 1) }.getOrNull()?.takeIf { it > 0 }?.let { uiIds[u] = it }
        }
        // Real recorded pet voices (res/raw). Pets without a clip keep their synthesised voice.
        for (p in PetType.entries) {
            val res = p.voiceClip() ?: continue
            runCatching { sp.load(app, res, 1) }.getOrNull()?.takeIf { it > 0 }?.let { petIds[p] = it }
        }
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

    /** Plays one of the cute UI icon sounds at a steady pitch (no wobble — these are designed clips). */
    fun playUi(sfx: UiSfx, volume: Float = SFX_VOLUME) {
        if (!enabled) return
        val id = uiIds[sfx] ?: return
        val sp = pool ?: return
        val vol = volume.coerceIn(0f, 1f)
        sp.play(id, vol, vol, 1, 0, 1f)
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
            // Real recorded coloring clips (res/raw) for the four drawing tools.
            ToolType.PENCIL -> { playUi(UiSfx.TOOL_PENCIL); buzz(8, 40) }
            ToolType.CRAYON -> { playUi(UiSfx.TOOL_CRAYON); buzz(12, 60) }
            ToolType.MARKER -> { playUi(UiSfx.TOOL_MARKER); buzz(10, 50) }
            ToolType.BRUSH -> { playUi(UiSfx.TOOL_BRUSH); buzz(14, 45) }
            ToolType.SPARKLE -> { playSparkle(); buzz(10, 60) }
            ToolType.STAMP -> { play(Sfx.STAMP); buzz(35, 190) }
            ToolType.BUCKET_FILL -> { play(Sfx.BUCKET); pattern(0, 25, 35, 40, 35, 60) }
            // Eraser keeps the older synthesised marker sound (not the new marker WAV clip).
            ToolType.ERASER -> { play(Sfx.MARKER); buzz(8, 40) }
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
        when (tool) {
            ToolType.SPARKLE -> playSparkle()
            // Eraser keeps the older synthesised marker sound (not the new marker WAV clip).
            ToolType.ERASER -> play(Sfx.MARKER, volume = 0.6f)
            else -> playUi(
                when (tool) {
                    ToolType.PENCIL -> UiSfx.TOOL_PENCIL
                    ToolType.CRAYON -> UiSfx.TOOL_CRAYON
                    ToolType.MARKER -> UiSfx.TOOL_MARKER
                    ToolType.BRUSH -> UiSfx.TOOL_BRUSH
                    else -> UiSfx.TOOL_MARKER
                },
                volume = 0.6f
            )
        }
        buzz(5, 25)
    }

    private fun playSparkle() {
        sparkleIdx = (sparkleIdx + 1 + rnd.nextInt(2)) % Sfx.SPARKLES.size
        // Magical brush is quieter than the other tools so the fairy chimes don't overpower
        // (30% off, then another 50% off → 0.35 of the normal SFX volume).
        play(Sfx.SPARKLES[sparkleIdx], volume = SFX_VOLUME * 0.35f, varyPitch = false)
    }

    fun cheer() {
        playUi(UiSfx.SUCCESS)
        pattern(0, 40, 50, 40, 50, 90)
    }

    fun tap() {
        playUi(UiSfx.BUTTON, volume = 0.9f)
    }

    /** Cheerful two-note chime played when a world or picture card is selected. */
    fun select() {
        play(Sfx.SELECT, volume = 0.85f, varyPitch = false)
    }

    /** Tapping a pet plays its real recorded voice (slight pitch wobble so repeats feel alive), or
     *  the synthesised [voice] for the two fantasy pets with no recording. */
    fun animal(pet: PetType) {
        val clip = petIds[pet]
        val sp = pool
        if (clip != null && sp != null) {
            if (enabled) {
                val rate = 0.96f + rnd.nextFloat() * 0.10f
                sp.play(clip, SFX_VOLUME, SFX_VOLUME, 1, 0, rate)
            }
        } else {
            play(pet.voice(), volume = 1f)
        }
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
