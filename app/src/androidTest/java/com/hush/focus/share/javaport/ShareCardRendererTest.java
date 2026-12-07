package com.hush.focus.share.javaport;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.hush.focus.R;
import com.hush.focus.data.local.javaport.Session;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Collections;

@RunWith(AndroidJUnit4.class)
public class ShareCardRendererTest {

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

    @Test
    public void weekCardPixelsMatchTheKotlinRenderer() throws IOException {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        File target = new File(cardDirectory(context), "hush-week.png");
        assertTrue(target.delete() || !target.exists());
        assertNotNull(com.hush.focus.share.ShareCardRenderer.INSTANCE.writeWeekCard(
                context,
                new com.hush.focus.share.ShareCardRenderer.WeekShareData(
                        5,
                        7200L,
                        82,
                        3,
                        4,
                        1200L
                )
        ));
        File kotlinCard = copyToKotlinCard(context, "hush-week.png", "kotlin-week.png");

        assertNotNull(ShareCardRenderer.writeWeekCard(
                context,
                new ShareCardRenderer.WeekShareData(5, 7200L, 82, 3, 4, 1200L)
        ));
        assertSamePixels(kotlinCard, new File(cardDirectory(context), "hush-week.png"));
    }

    @Test
    public void sessionCardPixelsMatchTheKotlinRenderer() throws IOException {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        long startedAt = 1_700_000_000_000L;
        com.hush.focus.data.local.Session kotlinSession =
                new com.hush.focus.data.local.Session(
                        41L,
                        null,
                        startedAt,
                        startedAt + 600_000L,
                        1500,
                        1200,
                        30,
                        1,
                        2,
                        0,
                        30,
                        91,
                        15L,
                        false,
                        true,
                        null
                );
        File target = new File(cardDirectory(context), "hush-session-41.png");
        assertTrue(target.delete() || !target.exists());
        assertNotNull(com.hush.focus.share.ShareCardRenderer.INSTANCE.writeSessionCard(
                context,
                kotlinSession,
                5,
                7
        ));
        File kotlinCard = copyToKotlinCard(
                context,
                "hush-session-41.png",
                "kotlin-session-41.png"
        );

        Session javaSession = new Session();
        javaSession.id = 41L;
        javaSession.startedAt = startedAt;
        javaSession.endedAt = startedAt + 600_000L;
        javaSession.plannedSec = 1500;
        javaSession.faceDownSec = 1200;
        javaSession.awaySec = 30;
        javaSession.strikes = 1;
        javaSession.graceReturns = 2;
        javaSession.tokensUsed = 0;
        javaSession.penaltySec = 30;
        javaSession.score = 91;
        javaSession.xpEarned = 15L;
        javaSession.strict = false;
        javaSession.completed = true;
        assertNotNull(ShareCardRenderer.writeSessionCard(context, javaSession, 5, 7));
        assertSamePixels(
                kotlinCard,
                new File(cardDirectory(context), "hush-session-41.png")
        );
    }

    private static File cardDirectory(Context context) {
        return new File(context.getCacheDir(), "shared");
    }

    private static File copyToKotlinCard(Context context, String from, String to)
            throws IOException {
        File source = new File(cardDirectory(context), from);
        File target = new File(cardDirectory(context), to);
        try (FileInputStream input = new FileInputStream(source);
             FileOutputStream output = new FileOutputStream(target)) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
        }
        return target;
    }

    private static void assertSamePixels(File expected, File actual) {
        Bitmap expectedBitmap = BitmapFactory.decodeFile(expected.getAbsolutePath());
        Bitmap actualBitmap = BitmapFactory.decodeFile(actual.getAbsolutePath());
        assertNotNull(expectedBitmap);
        assertNotNull(actualBitmap);
        try {
            assertTrue(expectedBitmap.sameAs(actualBitmap));
        } finally {
            expectedBitmap.recycle();
            actualBitmap.recycle();
        }
    }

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
