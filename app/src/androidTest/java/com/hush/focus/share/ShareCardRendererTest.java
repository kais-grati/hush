package com.hush.focus.share;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.BitmapFactory;
import android.net.Uri;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.hush.focus.R;
import com.hush.focus.data.local.Session;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.util.Collections;

/**
 * Tests for share card renderer behavior.
 */
@RunWith(AndroidJUnit4.class)
public class ShareCardRendererTest {

    /**
     * Tests week card is a 1080 by 1350 PNG.
     */
    @Test
    public void weekCardIsA1080By1350Png() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Uri uri = ShareCardRenderer.writeWeekCard(
                context,
                new ShareCardRenderer.WeekShareData(5, 7200, 82, 3, 4, 1200)
        );
        assertNotNull(uri);
        assertEquals("content", uri.getScheme());
        BitmapFactory.Options options = decodeBounds(context, "hush-week.png");
        assertEquals(1080, options.outWidth);
        assertEquals(1350, options.outHeight);
    }

    /**
     * Tests session card is a 1080 by 1350 PNG.
     */
    @Test
    public void sessionCardIsA1080By1350Png() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Session session = new Session();
        session.id = 41;
        session.startedAt = System.currentTimeMillis();
        session.plannedSec = 1500;
        session.faceDownSec = 1200;
        session.score = 91;
        Uri uri = ShareCardRenderer.writeSessionCard(context, session, 5, 7);
        assertNotNull(uri);
        BitmapFactory.Options options = decodeBounds(context, "hush-session-41.png");
        assertEquals(1080, options.outWidth);
        assertEquals(1350, options.outHeight);
    }

    /**
     * Tests weekly text formatting uses this week's sessions.
     */
    @Test
    public void weeklyTextFormattingUsesThisWeeksSessions() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Session session = new Session();
        session.completed = true;
        session.startedAt = System.currentTimeMillis();
        session.faceDownSec = 3600;
        session.score = 80;
        String text = ShareText.weeklyText(context, Collections.singletonList(session), 2);
        assertNotEquals(context.getString(R.string.share_card_nothing), text);
        assertTrue(text.contains("1h 0m"));
    }

    /**
     * Decodes bounds for a generated card.
     *
     * @param context application context
     * @param name display name
     * @return the bitmap bounds
     */
    private static BitmapFactory.Options decodeBounds(Context context, String name) {
        File file = new File(new File(context.getCacheDir(), "shared"), name);
        assertTrue(file.exists());
        assertTrue(file.length() > 0);
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getAbsolutePath(), options);
        return options;
    }
}
