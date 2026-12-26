package com.mn.mp3edit

import com.mn.mp3edit.ui.formatDuration
import com.mn.mp3edit.ui.formatTimeMs
import com.mn.mp3edit.ui.parseTimeMs
import com.mn.mp3edit.ui.theme.MnThemeOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AudioFormatAndTimeTest {
    @Test
    fun timeFormattingAndParsingRoundTrip() {
        assertEquals("01:05.250", formatTimeMs(65_250L))
        assertEquals(65_250L, parseTimeMs("01:05.250"))
        assertEquals("3:05", formatDuration(185_000L))
        assertNull(parseTimeMs("invalid"))
    }

    @Test
    fun mnMusicThemesAreComplete() {
        assertEquals(7, MnThemeOption.entries.size)
        assertEquals("Neon Night", MnThemeOption.NEON_NIGHT.displayName)
    }
}
