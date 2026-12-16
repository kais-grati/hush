package com.hush.focus.share;

import static org.junit.Assert.assertTrue;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.hush.focus.data.local.Sound;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.util.concurrent.TimeUnit;

/**
 * Tests for share audio behavior.
 */
@RunWith(AndroidJUnit4.class)
public class ShareAudioTest {



    /**
     * Tests bundled preview is cached and shared.
     */
    @Test
    public void bundledPreviewIsCachedAndShared() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Sound sound = new Sound();
        sound.id = 900001L;
        sound.previewUrl = "android.resource://com.hush.focus/raw/seed_rain";
        assertTrue(ShareAudio.sharePreview(context, sound).get(20, TimeUnit.SECONDS));

        File file = new File(new File(context.getCacheDir(), "audio"), "hush-preview-900001.ogg");
        assertTrue(file.exists());
        assertTrue(file.length() > 0L);

        InstrumentationRegistry.getInstrumentation().getUiAutomation().performGlobalAction(
                AccessibilityService.GLOBAL_ACTION_BACK
        );
    }
}
