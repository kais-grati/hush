package com.hush.focus.share;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * Tests for share text behavior.
 */
public class ShareTextTest {



    /**
     * Tests format focused matches expected.
     */
    @Test
    public void formatFocusedMatchesExpected() {
        assertEquals("0m", ShareText.formatFocused(0));
        assertEquals("0m", ShareText.formatFocused(59));
        assertEquals("1m", ShareText.formatFocused(60));
        assertEquals("1h 0m", ShareText.formatFocused(3600));
        assertEquals("1h 30m", ShareText.formatFocused(5400));
    }
}
