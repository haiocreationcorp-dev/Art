package com.tinypalette.app.core

import com.tinypalette.app.core.audio.MusicSynth
import com.tinypalette.app.core.audio.RATE
import com.tinypalette.app.core.audio.Sfx
import com.tinypalette.app.core.audio.SfxSynth
import com.tinypalette.app.core.audio.Wav
import com.tinypalette.app.core.audio.voice
import com.tinypalette.app.core.audio.words
import com.tinypalette.app.core.theme.WorldType
import com.tinypalette.app.data.pets.PetType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class AudioSynthTest {

    private fun peak(p: ShortArray) = p.maxOf { abs(it.toInt()) }

    @Test fun everySoundIsAudibleAndDoesNotClip() {
        for (s in Sfx.entries) {
            val pcm = SfxSynth.render(s)
            assertEquals("$s length", (RATE * s.seconds).toInt(), pcm.size)
            val top = peak(pcm)
            assertTrue("$s is silent", top > 1_000)
            assertTrue("$s clips", top <= Short.MAX_VALUE * 0.95)
        }
    }

    @Test fun soundsStartAndEndAtSilenceSoTheyNeverClick() {
        for (s in Sfx.entries) {
            val pcm = SfxSynth.render(s)
            assertTrue("$s starts loud", abs(pcm.first().toInt()) < 3_000)
            assertTrue("$s ends loud", abs(pcm.last().toInt()) < 1_500)
        }
    }

    @Test fun everyAnimalHasItsOwnWords() {
        // speech bubbles are all distinct
        assertEquals(PetType.entries.size, PetType.entries.map { it.words() }.toSet().size)
        // and every pet maps to a tappable voice sound (voices may be shared — few animal sounds)
        PetType.entries.forEach { it.voice() }
    }

    @Test fun eachWorldHasItsOwnLoopOfEightBars() {
        val songs = WorldType.entries.associateWith { MusicSynth.render(it) }
        for ((w, pcm) in songs) {
            assertTrue("$w is silent", peak(pcm) > 5_000)
            assertTrue("$w too short", pcm.size > RATE * 10)
        }
        val distinct = songs.values.map { it.size to it.take(RATE).sumOf { v -> abs(v.toInt()).toLong() } }.toSet()
        assertEquals("worlds sound alike", WorldType.entries.size, distinct.size)
    }

    @Test fun musicLoopsSeamlessly() {
        // The last samples must flow into the first ones, otherwise the loop point pops.
        for (w in WorldType.entries) {
            val pcm = MusicSynth.render(w)
            val jump = abs(pcm.last().toInt() - pcm.first().toInt())
            assertTrue("$w pops at the loop point ($jump)", jump < 4_000)
        }
    }

    @Test fun everySongIsWholeBarsAndNeverOutlastsItsChords() {
        for (w in WorldType.entries) {
            val beats = MusicSynth.beatsOf(w)
            assertEquals("$w is not whole bars", 0.0, beats % 4, 1e-9)
            assertTrue("$w is too short", beats >= 16)
        }
    }

    @Test fun noteTextParsesToTheRightPitchesAndLengths() {
        val notes = MusicSynth.parseMelody("C4 E4/2 Eb4*2 G4*2/3 r", shift = 0)
        assertEquals(listOf(60, 64, 63, 67, -1), notes.map { it.midi })
        assertEquals(listOf(1.0, 0.5, 2.0, 2.0 / 3, 1.0), notes.map { it.beats })
        assertEquals(62, MusicSynth.parseMelody("C4", shift = 2).single().midi)
    }

    @Test fun chordsAreBuiltFromRootThirdAndFifth() {
        assertEquals(listOf(48, 52, 55), MusicSynth.chord("C", 0).toList())
        assertEquals(listOf(48, 51, 55), MusicSynth.chord("Cm", 0).toList())
        assertEquals(listOf(55, 59, 62), MusicSynth.chord("G", 0).toList())
    }

    @Test fun musicIsRepeatable() {
        assertTrue(MusicSynth.render(WorldType.SAFARI).contentEquals(MusicSynth.render(WorldType.SAFARI)))
    }

    @Test fun wavHeaderIsValid() {
        val pcm = SfxSynth.render(Sfx.TAP)
        val wav = Wav.encode(pcm)
        assertEquals(44 + pcm.size * 2, wav.size)
        assertEquals("RIFF", String(wav, 0, 4))
        assertEquals("WAVE", String(wav, 8, 4))
        assertEquals("data", String(wav, 36, 4))
        assertNotEquals(0, wav[44].toInt() + wav[45].toInt() + wav[200].toInt() + wav[201].toInt())
    }
}
