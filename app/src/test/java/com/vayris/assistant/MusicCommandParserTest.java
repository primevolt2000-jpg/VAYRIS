package com.vayris.assistant;

import org.junit.Test;
import static org.junit.Assert.*;

public class MusicCommandParserTest {
    @Test public void parsesEgyptianArabicRequest() {
        assertEquals("believer", MusicCommandParser.extractSongQuery("شغل أغنية Believer"));
    }
    @Test public void parsesConversationalSpotifyRequest() {
        assertEquals("shape of you", MusicCommandParser.extractSongQuery("ممكن تشغللي Shape of You على Spotify"));
    }
    @Test public void parsesLongNaturalPhrase() {
        assertEquals("blinding lights", MusicCommandParser.extractSongQuery("أنا عايز أشغل أغنية Blinding Lights"));
    }
    @Test public void parsesEnglishRequest() {
        assertEquals("daft punk", MusicCommandParser.extractSongQuery("play Daft Punk"));
    }
    @Test public void doesNotTreatAppLaunchAsMusic() {
        assertFalse(MusicCommandParser.isMusicIntent("افتح واتساب"));
    }
    @Test public void stripsLocalPlayerPreference() {
        assertEquals("believer", MusicCommandParser.extractSongQuery("شغل أغنية Believer من الموبايل"));
    }
    @Test public void asksForTitleWhenMissing() {
        assertEquals("", MusicCommandParser.extractSongQuery("شغل أغنية"));
    }
}