package com.tinypalette.app.core.audio

import com.tinypalette.app.core.theme.WorldType
import kotlin.math.pow
import kotlin.random.Random

/**
 * Distinct, rich, kid-friendly background music per world.
 * Each world features its own unique theme, instruments, rhythm, bassline, and atmosphere,
 * all synthesised in-memory (procedural audio, SPEC O-2).
 *
 * Melody text: `E4` = note + octave, `F#4`/`Eb4` = sharp/flat, `r` = rest. A beat is 1 by default;
 * `*2` doubles it, `/2` halves it, `*2/3` is two thirds of a beat (triplets), e.g. `D4*1.5`.
 */
object MusicSynth {
    private enum class Style {
        SAFARI_JUNGLE,
        SKY_BREEZE,
        GARDEN_MUSIC_BOX,
        CRITTERS_TIPTOE,
        CHIBI_KAWAII,
        COSMIC_DREAM
    }

    private class Song(
        val bpm: Int, val shift: Int, val melody: String, val chords: String,
        val lead: Partials, val leadTau: Double, val style: Style, val seed: Int
    )

    private val MARIMBA: Partials = listOf(1.0 to 1.0, 2.0 to 0.45, 3.0 to 0.15, 4.0 to 0.08)
    private val FLUTE: Partials = listOf(1.0 to 1.0, 2.0 to 0.12, 3.0 to 0.04)
    private val MUSIC_BOX: Partials = listOf(1.0 to 1.0, 2.0 to 0.35, 2.76 to 0.20, 4.0 to 0.12, 5.4 to 0.08)
    private val PIZZICATO: Partials = listOf(1.0 to 1.0, 2.0 to 0.65, 3.0 to 0.35, 4.0 to 0.15)
    private val KAWAII_LEAD: Partials = listOf(1.0 to 1.0, 2.0 to 0.50, 3.0 to 0.30, 4.0 to 0.20, 5.0 to 0.10)
    private val SPACE_BELL: Partials = listOf(1.0 to 1.0, 2.0 to 0.25, 3.0 to 0.12, 4.0 to 0.08, 6.0 to 0.04)

    // Safari: Bouncy African safari jungle groove, cheerful and syncopated.
    private const val SAFARI_TUNE =
        "E4 E4 G4 A4  G4 E4 D4 C4  D4 E4 G4 E4  D4*1.5 C4/2 C4*2  " +
        "E4 E4 G4 A4  G4 E4 D4 C4  D4 E4 G4 E4  D4*1.5 C4/2 C4*2  " +
        "A4 A4 G4 E4  G4 A4 G4 E4  D4 E4 G4 A4  G4*1.5 E4/2 D4*2  " +
        "E4 E4 G4 A4  G4 E4 D4 C4  D4 E4 G4 E4  D4*1.5 C4/2 C4*2"
    private const val SAFARI_CHORDS = "C F C G  C F C G  F C F G  C F C G"

    // Sky: Light, airy, soaring through blue clouds, joyful whistle/flute.
    private const val SKY_TUNE =
        "G4 E4 F4 G4  A4 G4 F4 E4  D4 E4 F4 D4  E4 G4 C5*2  " +
        "C5 B4 A4 G4  A4 G4 F4 E4  F4 E4 D4 G4  E4 D4 C4*2"
    private const val SKY_CHORDS = "C G Am F  C G F C"

    // Garden: Sweet, enchanting fairy-tale music box with cascading crystal bells.
    private const val GARDEN_TUNE =
        "E4 G4 C5 B4  A4 G4 E4 D4  C4 D4 E4 G4  E4*2 D4*2  " +
        "E5 G5 C6 B5  A5 G5 E5 D5  C5 E5 D5 G4  C5*4"
    private const val GARDEN_CHORDS = "C Em F G  C Em F G"

    // Critters: Quirky, sneaky, bouncy night garden tiptoe in a playful minor key.
    private const val CRITTERS_TUNE =
        "C4 Eb4 G4 C5  Bb4 G4 Eb4 D4  C4 D4 Eb4 F4  G4*2 G4*2  " +
        "G4/2 Ab4/2 G4/2 F4/2 Eb4 C4  D4/2 Eb4/2 D4/2 C4/2 B3 G3  C4 Eb4 G4 D4  C4*4"
    private const val CRITTERS_CHORDS = "Cm Fm G Cm  Cm Fm G Cm"

    // Chibi: Upbeat, ultra-kawaii bouncy J-Pop anime theme, energetic and bright.
    private const val CHIBI_TUNE =
        "E4 G4 A4 G4  C5 A4 G4 E4  D4 E4 G4 E4  D4 C4 D4*2  " +
        "E4 G4 A4 C5  D5 C5 A4 G4  A4 G4 E4 D4  C4*4"
    private const val CHIBI_CHORDS = "F G Em Am  F G C C"

    // Cosmic: Dreamy, floating space synth with glowing star bells and deep warm sub-pad.
    private const val COSMIC_TUNE =
        "C4 G4 E4 G4  A4*1.5 B4/2 C5*2  B4 G4 A4 F4  G4*4  " +
        "E4 G4 C5 B4  A4 F4 G4 E4  F4 D4 E4 G4  C4*4"
    private const val COSMIC_CHORDS = "C Em F G  Am Em F C"

    private fun songFor(world: WorldType) = when (world) {
        WorldType.SAFARI     -> Song(112, 0, SAFARI_TUNE,   SAFARI_CHORDS,   MARIMBA,      0.30, Style.SAFARI_JUNGLE,    11)
        WorldType.SKY        -> Song(94,  2, SKY_TUNE,      SKY_CHORDS,      FLUTE,        0.50, Style.SKY_BREEZE,       22)
        WorldType.OCEAN      -> Song(84,  2, SKY_TUNE,      SKY_CHORDS,      FLUTE,        0.70, Style.SKY_BREEZE,       77)
        WorldType.CRITTERS   -> Song(96,  0, CRITTERS_TUNE, CRITTERS_CHORDS, PIZZICATO,    0.22, Style.CRITTERS_TIPTOE,  44)
        WorldType.GARDEN     -> Song(84,  0, GARDEN_TUNE,   GARDEN_CHORDS,   MUSIC_BOX,    0.65, Style.GARDEN_MUSIC_BOX, 33)
        WorldType.FRUITY     -> Song(104, 5, CHIBI_TUNE,    CHIBI_CHORDS,    KAWAII_LEAD,  0.28, Style.CHIBI_KAWAII,     88)
        WorldType.KITCHEN    -> Song(96,  0, GARDEN_TUNE,   GARDEN_CHORDS,   MUSIC_BOX,    0.55, Style.GARDEN_MUSIC_BOX, 99)
        WorldType.NATURE     -> Song(80,  0, GARDEN_TUNE,   GARDEN_CHORDS,   FLUTE,        0.60, Style.GARDEN_MUSIC_BOX, 101)
        WorldType.CHIBI      -> Song(128, 5, CHIBI_TUNE,    CHIBI_CHORDS,    KAWAII_LEAD,  0.25, Style.CHIBI_KAWAII,     55)
        WorldType.FANTASY    -> Song(88,  2, GARDEN_TUNE,   GARDEN_CHORDS,   MUSIC_BOX,    0.75, Style.GARDEN_MUSIC_BOX, 102)
        WorldType.DINO       -> Song(100, 0, SAFARI_TUNE,   SAFARI_CHORDS,   MARIMBA,      0.35, Style.SAFARI_JUNGLE,    103)
        WorldType.COSMIC     -> Song(72,  2, COSMIC_TUNE,   COSMIC_CHORDS,   SPACE_BELL,   0.90, Style.COSMIC_DREAM,     66)
        WorldType.WHEELS     -> Song(116, 0, SAFARI_TUNE,   SAFARI_CHORDS,   PIZZICATO,    0.20, Style.SAFARI_JUNGLE,    104)
        WorldType.HEROES     -> Song(108, 5, CHIBI_TUNE,    CHIBI_CHORDS,    KAWAII_LEAD,  0.30, Style.CHIBI_KAWAII,     105)
        WorldType.WORLD_TRIP -> Song(90,  2, SKY_TUNE,      SKY_CHORDS,      FLUTE,        0.55, Style.SKY_BREEZE,       106)
        WorldType.FESTIVAL   -> Song(120, 5, CHIBI_TUNE,    CHIBI_CHORDS,    KAWAII_LEAD,  0.22, Style.CHIBI_KAWAII,     107)
        WorldType.SPORTS     -> Song(130, 0, SAFARI_TUNE,   SAFARI_CHORDS,   MARIMBA,      0.25, Style.SAFARI_JUNGLE,    108)
        WorldType.TOYS       -> Song(112, 5, CHIBI_TUNE,    CHIBI_CHORDS,    KAWAII_LEAD,  0.28, Style.CHIBI_KAWAII,     109)
        WorldType.PATTERN    -> Song(96,  2, GARDEN_TUNE,   GARDEN_CHORDS,   MUSIC_BOX,    0.60, Style.GARDEN_MUSIC_BOX, 110)
        WorldType.FUTURE     -> Song(80,  2, COSMIC_TUNE,   COSMIC_CHORDS,   SPACE_BELL,   0.85, Style.COSMIC_DREAM,     111)
    }

    private fun hz(midi: Int) = 440.0 * 2.0.pow((midi - 69) / 12.0)

    private val SEMITONE = mapOf('C' to 0, 'D' to 2, 'E' to 4, 'F' to 5, 'G' to 7, 'A' to 9, 'B' to 11)
    private val NOTE = Regex("""^([A-Gr])([#b]?)(\d?)(?:\*([0-9.]+))?(?:/([0-9.]+))?$""")

    /** A note: [midi] is -1 for a rest; [beats] is its length. */
    internal class Note(val midi: Int, val beats: Double)

    internal fun parseMelody(text: String, shift: Int): List<Note> =
        text.split(Regex("\\s+")).filter { it.isNotEmpty() }.map { token ->
            val m = NOTE.matchEntire(token) ?: error("Bad note '$token'")
            val (name, acc, oct, mul, div) = m.destructured
            val beats = (mul.ifEmpty { "1" }.toDouble()) / (div.ifEmpty { "1" }.toDouble())
            if (name == "r") Note(-1, beats) else {
                val semi = SEMITONE.getValue(name[0]) + if (acc == "#") 1 else if (acc == "b") -1 else 0
                Note(12 * (oct.toInt() + 1) + semi + shift, beats)
            }
        }

    /** Root, third and fifth of a chord such as `C`, `Am` or `Eb` (lowest octave is C3 = 48). */
    internal fun chord(name: String, shift: Int): IntArray {
        val minor = name.endsWith("m")
        val body = if (minor) name.dropLast(1) else name
        val root = 48 + SEMITONE.getValue(body[0]) + (if (body.endsWith("b")) -1 else if (body.endsWith("#")) 1 else 0) + shift
        return intArrayOf(root, root + if (minor) 3 else 4, root + 7)
    }

    /** Length of a song in beats (always whole bars of four). */
    internal fun beatsOf(world: WorldType): Double {
        val s = songFor(world)
        val sum = parseMelody(s.melody, s.shift).sumOf { it.beats }
        return Math.ceil(sum / 4.0 - 1e-6) * 4
    }

    fun render(world: WorldType): ShortArray {
        val s = songFor(world)
        val beat = 60.0 / s.bpm
        val notes = parseMelody(s.melody, s.shift)
        val totalBeats = beatsOf(world)
        val bars = (totalBeats / 4).toInt()
        val chords = s.chords.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val m = Mix(totalBeats * beat, loop = true)
        val rnd = Random(s.seed)

        // Accompaniment tailored specifically to the world's musical personality
        when (s.style) {
            Style.SAFARI_JUNGLE -> {
                // Syncopated bouncy jungle bass + kalimba triplets + bongo/woodblock rhythm
                for (bar in 0 until bars) {
                    val (root, third, fifth) = chord(chords[bar % chords.size], s.shift).let { Triple(it[0], it[1], it[2]) }
                    val at = bar * 4 * beat
                    // Bouncy jungle walking bass
                    m.tone(at, beat * 0.9, hz(root), gain = 0.55, attack = 0.01, tau = 0.35, partials = SOFT)
                    m.tone(at + 1.5 * beat, beat * 0.8, hz(third), gain = 0.45, attack = 0.01, tau = 0.3, partials = SOFT)
                    m.tone(at + 2.5 * beat, beat * 0.8, hz(fifth - 12), gain = 0.5, attack = 0.01, tau = 0.3, partials = SOFT)
                    m.tone(at + 3.5 * beat, beat * 0.6, hz(root), gain = 0.4, attack = 0.01, tau = 0.25, partials = SOFT)

                    // Kalimba rolls
                    val kalimba = intArrayOf(root + 12, third + 12, fifth + 12, root + 24)
                    for (i in 0 until 8) {
                        val note = kalimba[if (i % 2 == 0) (i / 2) % 3 else 3]
                        m.tone(at + i * beat / 2, beat * 0.4, hz(note), gain = 0.22, attack = 0.005, tau = 0.15, partials = MARIMBA)
                    }

                    // Percussion: woodblock on 2 and 4, shaker groove on 16ths
                    m.noise(at + beat, 0.03, gain = 0.35, dark = 0.4, bright = false, tau = 0.02, rnd = rnd)
                    m.noise(at + 3 * beat, 0.03, gain = 0.35, dark = 0.4, bright = false, tau = 0.02, rnd = rnd)
                    for (step in 0 until 8) {
                        m.noise(at + step * beat / 2, 0.02, gain = 0.08, dark = 0.1, bright = true, tau = 0.01, rnd = rnd)
                    }
                }
            }

            Style.SKY_BREEZE -> {
                // Floating acoustic bass + ascending harp runs + soft airy breeze
                for (bar in 0 until bars) {
                    val (root, third, fifth) = chord(chords[bar % chords.size], s.shift).let { Triple(it[0], it[1], it[2]) }
                    val at = bar * 4 * beat
                    // Long smooth gliding bass
                    m.tone(at, beat * 2.0, hz(root), gain = 0.45, attack = 0.04, tau = 1.2, partials = SOFT)
                    m.tone(at + 2 * beat, beat * 1.8, hz(fifth - 12), gain = 0.4, attack = 0.04, tau = 1.0, partials = SOFT)

                    // Ascending sweeping harp arpeggios
                    val harp = intArrayOf(root + 12, third + 12, fifth + 12, root + 24, fifth + 12, third + 12)
                    for (i in 0 until 6) {
                        m.tone(at + i * beat * 0.6, beat * 0.8, hz(harp[i]), gain = 0.18, attack = 0.01, tau = 0.45, partials = FLUTE)
                    }
                    // Light airy breeze flutter
                    m.noise(at + 0.5 * beat, 0.15, gain = 0.06, dark = 0.8, bright = true, attack = 0.05, tau = 0.12, rnd = rnd)
                }
            }

            Style.GARDEN_MUSIC_BOX -> {
                // Delicate music box cascading arpeggios + warm pizzicato bass
                val boxArp = intArrayOf(0, 1, 2, 1, 0, 2, 1, 2)
                for (bar in 0 until bars) {
                    val (root, third, fifth) = chord(chords[bar % chords.size], s.shift).let { Triple(it[0], it[1], it[2]) }
                    val at = bar * 4 * beat
                    // Warm gentle bass notes on 1 and 3
                    m.tone(at, beat * 1.8, hz(root), gain = 0.4, attack = 0.01, tau = 0.7, partials = SOFT)
                    m.tone(at + 2 * beat, beat * 1.8, hz(third - 12), gain = 0.35, attack = 0.01, tau = 0.7, partials = SOFT)

                    // Sparkling high music box arpeggios
                    val boxNotes = intArrayOf(root + 24, third + 24, fifth + 24)
                    for (i in 0 until 8) {
                        m.tone(at + i * beat / 2, beat * 0.7, hz(boxNotes[boxArp[i]]), gain = 0.22, attack = 0.003, tau = 0.35, partials = MUSIC_BOX)
                    }
                }
            }

            Style.CRITTERS_TIPTOE -> {
                // Staccato pizzicato walking bass + curious drops + cricket woodblock ticks
                for (bar in 0 until bars) {
                    val (root, third, fifth) = chord(chords[bar % chords.size], s.shift).let { Triple(it[0], it[1], it[2]) }
                    val at = bar * 4 * beat
                    // Tiptoe walking bass
                    m.tone(at, beat * 0.4, hz(root), gain = 0.6, attack = 0.005, tau = 0.15, partials = PIZZICATO)
                    m.tone(at + beat, beat * 0.4, hz(third), gain = 0.5, attack = 0.005, tau = 0.15, partials = PIZZICATO)
                    m.tone(at + 2 * beat, beat * 0.4, hz(fifth), gain = 0.55, attack = 0.005, tau = 0.15, partials = PIZZICATO)
                    m.tone(at + 3 * beat, beat * 0.4, hz(third), gain = 0.5, attack = 0.005, tau = 0.15, partials = PIZZICATO)

                    // Quirky staccato chord taps on the offbeats
                    val tapNotes = intArrayOf(root + 12, third + 12, fifth + 12)
                    for (i in intArrayOf(1, 3, 5, 7)) {
                        val pick = tapNotes[(i / 2) % 3]
                        m.tone(at + i * beat / 2, beat * 0.3, hz(pick), gain = 0.2, attack = 0.004, tau = 0.12, partials = PIZZICATO)
                    }

                    // Cricket click percussion
                    m.noise(at + 0.5 * beat, 0.02, gain = 0.15, dark = 0.2, bright = true, tau = 0.01, rnd = rnd)
                    m.noise(at + 2.5 * beat, 0.02, gain = 0.15, dark = 0.2, bright = true, tau = 0.01, rnd = rnd)
                }
            }

            Style.CHIBI_KAWAII -> {
                // Pumping octave bass + fast bubble synth arpeggios + energetic pop pulse
                for (bar in 0 until bars) {
                    val (root, third, fifth) = chord(chords[bar % chords.size], s.shift).let { Triple(it[0], it[1], it[2]) }
                    val at = bar * 4 * beat
                    // Pumping octave synth bass
                    for (step in 0 until 8) {
                        val pitch = if (step % 2 == 0) root else root + 12
                        m.tone(at + step * beat / 2, beat * 0.4, hz(pitch), gain = 0.45, attack = 0.008, tau = 0.2, partials = BUZZ)
                    }

                    // Fast bubbly synth sparkle arpeggios
                    val popArp = intArrayOf(root + 12, third + 12, fifth + 12, root + 24)
                    for (step in 0 until 8) {
                        m.tone(at + step * beat / 2, beat * 0.35, hz(popArp[step % 4]), gain = 0.18, attack = 0.005, tau = 0.18, partials = KAWAII_LEAD)
                    }

                    // Pop handclap / snare on beats 2 and 4
                    m.noise(at + beat, 0.04, gain = 0.28, dark = 0.5, bright = false, tau = 0.025, rnd = rnd)
                    m.noise(at + 3 * beat, 0.04, gain = 0.28, dark = 0.5, bright = false, tau = 0.025, rnd = rnd)
                }
            }

            Style.COSMIC_DREAM -> {
                // Deep warm sub-pad bass + shimmering cosmic star pulses
                for (bar in 0 until bars) {
                    val (root, third, fifth) = chord(chords[bar % chords.size], s.shift).let { Triple(it[0], it[1], it[2]) }
                    val at = bar * 4 * beat
                    // Long resonant space pad bass
                    m.tone(at, beat * 3.8, hz(root - 12), gain = 0.5, attack = 0.08, tau = 2.5, partials = SOFT)

                    // Distant twinkling star pulses
                    val starPitches = intArrayOf(root + 24, fifth + 24, third + 24)
                    for (i in 0 until 3) {
                        m.tone(at + i * beat * 1.33, beat * 1.2, hz(starPitches[i]), gain = 0.15, attack = 0.02, tau = 0.8, partials = BELL)
                    }

                    // Soft cosmic dust sparkle
                    m.noise(at + beat * 2, 0.1, gain = 0.05, dark = 0.7, bright = true, attack = 0.04, tau = 0.08, rnd = rnd)
                }
            }
        }

        // Melody lead
        var t = 0.0
        for (n in notes) {
            if (n.midi >= 0) {
                m.tone(t * beat, n.beats * beat + 0.12, hz(n.midi), gain = 0.9, attack = 0.006, tau = s.leadTau, partials = s.lead)
            }
            t += n.beats
        }

        // Tail echo for rich spaciousness
        m.echo(beat * 0.75, 0.25)
        return m.pcm(0.85)
    }
}
