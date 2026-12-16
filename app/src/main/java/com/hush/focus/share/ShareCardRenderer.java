package com.hush.focus.share;

import android.app.Activity;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.net.Uri;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.content.res.ResourcesCompat;

import com.hush.focus.R;
import com.hush.focus.data.local.Session;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Quiet, local share cards rendered straight to a Canvas and handed to the
 */
public final class ShareCardRenderer {

    private static final int CARD_WIDTH = 1080;
    private static final int CARD_HEIGHT = 1350;
    private static final float CENTER_X = 540f;
    private static final float SIDE_MARGIN = 90f;
    private static final float HEADER_BASELINE = 122f;
    private static final float RING_CENTER_Y = 396f;
    private static final float RING_RADIUS = 164f;
    private static final float RING_STROKE = 18f;
    private static final float META_BASELINE = 638f;
    private static final float STAT_BASELINE = 860f;
    private static final float CAPTION_BASELINE = 922f;
    private static final float HAIRLINE_Y = 1058f;
    private static final float BOTTOM_BASELINE = 1142f;
    private static final float FOOTER_BASELINE = 1236f;



    /**
     * Input values for a weekly share card.
     */
    public static final class WeekShareData {
        private final int sessions;
        private final long focusedSec;
        private final int avgScore;
        private final int bestStreak;
        private final int level;
        private final long xp;



        /**
         * Creates a new WeekShareData instance.
         *
         * @param sessions the sessions
         * @param focusedSec the focused sec
         * @param avgScore the avg score
         * @param bestStreak the best streak
         * @param level player level
         * @param xp experience points
         */
        public WeekShareData(
                int sessions,
                long focusedSec,
                int avgScore,
                int bestStreak,
                int level,
                long xp
        ) {
            this.sessions = sessions;
            this.focusedSec = focusedSec;
            this.avgScore = avgScore;
            this.bestStreak = bestStreak;
            this.level = level;
            this.xp = xp;
        }

        public int getSessions() {
            return sessions;
        }

        public long getFocusedSec() {
            return focusedSec;
        }

        public int getAvgScore() {
            return avgScore;
        }

        public int getBestStreak() {
            return bestStreak;
        }

        public int getLevel() {
            return level;
        }

        public long getXp() {
            return xp;
        }
    }

    private ShareCardRenderer() {
    }

    public static boolean shareWeekCard(Context context, WeekShareData data) {
        Uri uri = writeWeekCard(context, data);
        return uri != null && shareUri(context, uri);
    }



    /**
     * Shares session card.
     *
     * @param context application context
     * @param session session data
     * @param level player level
     * @param streak the streak
     * @return true when the condition holds
     */
    public static boolean shareSessionCard(
            Context context,
            Session session,
            int level,
            int streak
    ) {
        Uri uri = writeSessionCard(context, session, level, streak);
        return uri != null && shareUri(context, uri);
    }



    /**
     * Write week card.
     *
     * @param context application context
     * @param data the data
     * @return the resulting value
     */
    @Nullable
    public static Uri writeWeekCard(Context context, WeekShareData data) {
        Bitmap bitmap = null;
        try {
            File file = cardFile(context, "hush-week.png");
            bitmap = renderWeekCard(context, data);
            writePng(bitmap, file);
            return FileProvider.getUriForFile(context, fileProviderAuthority(context), file);
        } catch (RuntimeException | IOException error) {
            return null;
        } finally {
            if (bitmap != null) {
                bitmap.recycle();
            }
        }
    }



    /**
     * Write session card.
     *
     * @param context application context
     * @param session session data
     * @param level player level
     * @param streak the streak
     * @return the resulting value
     */
    @Nullable
    public static Uri writeSessionCard(
            Context context,
            Session session,
            int level,
            int streak
    ) {
        Bitmap bitmap = null;
        try {
            File file = cardFile(context, "hush-session-" + session.id + ".png");
            bitmap = renderSessionCard(context, session, level, streak);
            writePng(bitmap, file);
            return FileProvider.getUriForFile(context, fileProviderAuthority(context), file);
        } catch (RuntimeException | IOException error) {
            return null;
        } finally {
            if (bitmap != null) {
                bitmap.recycle();
            }
        }
    }



    /**
     * Renders week card.
     *
     * @param context application context
     * @param data the data
     * @return the resulting value
     */
    private static Bitmap renderWeekCard(Context context, WeekShareData data) {
        CardPalette palette = new CardPalette(context);
        Bitmap bitmap = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        drawBackdrop(canvas, palette);

        drawHeader(canvas, context, palette, context.getString(R.string.onb_share_this_week));

        int score = Math.min(Math.max(data.getAvgScore(), 0), 100);
        drawRing(
                canvas,
                palette,
                score / 100f,
                String.valueOf(score),
                context.getString(R.string.onb_share_avg_score)
        );

        int level = Math.max(data.getLevel(), 1);
        String meta = context.getString(
                R.string.onb_share_level_xp,
                level,
                formatXp(data.getXp())
        );
        drawTrackedCentered(canvas, meta, CENTER_X, META_BASELINE, palette.metaPaint, 4f);

        drawStat(
                canvas,
                palette,
                focusedLabel(data.getFocusedSec()),
                context.getString(R.string.onb_share_focused_week)
        );

        drawHairline(canvas, palette);

        String summary = context.getString(
                R.string.onb_share_sessions_streak,
                Math.max(data.getSessions(), 0),
                Math.max(data.getBestStreak(), 0)
        );
        drawCentered(canvas, summary, CENTER_X, BOTTOM_BASELINE, palette.bottomPaint);
        drawTrackedCentered(
                canvas,
                context.getString(R.string.onb_share_footer),
                CENTER_X,
                FOOTER_BASELINE,
                palette.footerPaint,
                2.5f
        );

        return bitmap;
    }



    /**
     * Renders session card.
     *
     * @param context application context
     * @param session session data
     * @param level player level
     * @param streak the streak
     * @return the resulting value
     */
    private static Bitmap renderSessionCard(
            Context context,
            Session session,
            int level,
            int streak
    ) {
        CardPalette palette = new CardPalette(context);
        Bitmap bitmap = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        drawBackdrop(canvas, palette);

        drawHeader(canvas, context, palette, context.getString(R.string.onb_share_focus_block));

        int score = Math.min(Math.max(session.score, 0), 100);
        drawRing(
                canvas,
                palette,
                score / 100f,
                String.valueOf(score),
                context.getString(R.string.onb_share_score)
        );

        String levelAndStreak = context.getString(
                R.string.onb_share_level_streak,
                Math.max(level, 1),
                Math.max(streak, 0)
        );
        drawTrackedCentered(
                canvas,
                levelAndStreak,
                CENTER_X,
                META_BASELINE,
                palette.metaPaint,
                4f
        );

        drawStat(
                canvas,
                palette,
                focusedSessionLabel(session.faceDownSec),
                context.getString(R.string.onb_share_focused)
        );

        drawHairline(canvas, palette);

        drawTrackedCentered(
                canvas,
                sessionDate(session.startedAt),
                CENTER_X,
                BOTTOM_BASELINE,
                palette.bottomPaint,
                3f
        );
        drawTrackedCentered(
                canvas,
                context.getString(
                        R.string.onb_share_planned,
                        Math.max(session.plannedSec, 0) / 60
                ),
                CENTER_X,
                FOOTER_BASELINE,
                palette.footerPaint,
                2.5f
        );

        return bitmap;
    }



    /**
     * Draws backdrop.
     *
     * @param canvas the canvas
     * @param palette the palette
     */
    private static void drawBackdrop(Canvas canvas, CardPalette palette) {
        canvas.drawColor(palette.bg);
        Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        glowPaint.setShader(new RadialGradient(
                CENTER_X,
                RING_CENTER_Y - 4f,
                420f,
                new int[]{
                        withAlpha(palette.accent, 0.16f),
                        withAlpha(palette.accent, 0.035f),
                        Color.TRANSPARENT
                },
                new float[]{0f, 0.55f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawCircle(CENTER_X, RING_CENTER_Y - 4f, 420f, glowPaint);
    }



    /**
     * Draws header.
     *
     * @param canvas the canvas
     * @param context application context
     * @param palette the palette
     * @param rightLabel the right label
     */
    private static void drawHeader(
            Canvas canvas,
            Context context,
            CardPalette palette,
            String rightLabel
    ) {
        drawTracked(
                canvas,
                context.getString(R.string.onb_wordmark),
                SIDE_MARGIN,
                HEADER_BASELINE,
                palette.wordmarkPaint,
                14f
        );
        float width = trackedWidth(rightLabel, palette.headerPaint, 4f);
        drawTracked(
                canvas,
                rightLabel,
                CARD_WIDTH - SIDE_MARGIN - width,
                HEADER_BASELINE,
                palette.headerPaint,
                4f
        );
    }



    /**
     * Draws ring.
     *
     * @param canvas the canvas
     * @param palette the palette
     * @param progress the progress
     * @param value value to apply
     * @param label the label
     */
    private static void drawRing(
            Canvas canvas,
            CardPalette palette,
            float progress,
            String value,
            String label
    ) {
        RectF rect = new RectF(
                CENTER_X - RING_RADIUS,
                RING_CENTER_Y - RING_RADIUS,
                CENTER_X + RING_RADIUS,
                RING_CENTER_Y + RING_RADIUS
        );
        float sweep = 360f * Math.min(Math.max(progress, 0f), 1f);

        Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(RING_STROKE);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);
        trackPaint.setColor(palette.hairline);
        canvas.drawArc(rect, -90f, 360f, false, trackPaint);

        if (sweep > 0.25f) {
            Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            glowPaint.setStyle(Paint.Style.STROKE);
            glowPaint.setStrokeWidth(RING_STROKE * 2.4f);
            glowPaint.setStrokeCap(Paint.Cap.ROUND);
            glowPaint.setColor(withAlpha(palette.accent, 0.14f));
            canvas.drawArc(rect, -90f, sweep, false, glowPaint);

            Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            progressPaint.setStyle(Paint.Style.STROKE);
            progressPaint.setStrokeWidth(RING_STROKE);
            progressPaint.setStrokeCap(Paint.Cap.ROUND);
            progressPaint.setColor(palette.accent);
            canvas.drawArc(rect, -90f, sweep, false, progressPaint);

            if (sweep < 359f) {
                double angle = Math.toRadians(-90.0 + sweep);
                float headX = CENTER_X + RING_RADIUS * (float) Math.cos(angle);
                float headY = RING_CENTER_Y + RING_RADIUS * (float) Math.sin(angle);
                Paint headPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                headPaint.setStyle(Paint.Style.FILL);
                headPaint.setColor(palette.accentBright);
                canvas.drawCircle(headX, headY, RING_STROKE * 0.4f, headPaint);
            }
        }

        drawCentered(
                canvas,
                value,
                CENTER_X,
                baselineForCenter(palette.ringValuePaint, RING_CENTER_Y - 14f),
                palette.ringValuePaint
        );
        drawTrackedCentered(
                canvas,
                label,
                CENTER_X,
                RING_CENTER_Y + 94f,
                palette.ringLabelPaint,
                5f
        );
    }



    /**
     * Draws stat.
     *
     * @param canvas the canvas
     * @param palette the palette
     * @param value value to apply
     * @param caption the caption
     */
    private static void drawStat(
            Canvas canvas,
            CardPalette palette,
            String value,
            String caption
    ) {
        drawCentered(canvas, value, CENTER_X, STAT_BASELINE, palette.statPaint);
        drawTrackedCentered(canvas, caption, CENTER_X, CAPTION_BASELINE, palette.captionPaint, 5f);
    }



    /**
     * Draws hairline.
     *
     * @param canvas the canvas
     * @param palette the palette
     */
    private static void drawHairline(Canvas canvas, CardPalette palette) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(palette.hairline);
        paint.setStrokeWidth(1.5f);
        canvas.drawLine(SIDE_MARGIN, HAIRLINE_Y, CARD_WIDTH - SIDE_MARGIN, HAIRLINE_Y, paint);
    }



    /**
     * Shares uri.
     *
     * @param context application context
     * @param uri resource URI
     * @return true when the condition holds
     */
    private static boolean shareUri(Context context, Uri uri) {
        try {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("image/png");
            send.putExtra(Intent.EXTRA_STREAM, uri);
            send.setClipData(ClipData.newRawUri("hush-card", uri));
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            Intent chooser = Intent.createChooser(
                    send,
                    context.getString(R.string.share_chooser_title)
            );
            chooser.setClipData(send.getClipData());
            chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            if (!(context instanceof Activity)) {
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            }
            context.startActivity(chooser);
            return true;
        } catch (RuntimeException error) {
            return false;
        }
    }



    /**
     * Card file.
     *
     * @param context application context
     * @param name display name
     * @return the resulting value
     */
    private static File cardFile(Context context, String name) {
        File directory = new File(context.getCacheDir(), "shared");
        if (!directory.exists()) {
            directory.mkdirs();
        }
        return new File(directory, name);
    }



    /**
     * Write png.
     *
     * @param bitmap the bitmap
     * @param file the file
     */
    private static void writePng(Bitmap bitmap, File file) throws IOException {
        try (BufferedOutputStream output =
                     new BufferedOutputStream(new FileOutputStream(file))) {
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                throw new IllegalStateException("Could not encode the share card");
            }
        }
    }

    private static String fileProviderAuthority(Context context) {
        return context.getPackageName() + ".fileprovider";
    }



    /**
     * Focused label.
     *
     * @param seconds duration in seconds
     * @return the text value
     */
    private static String focusedLabel(long seconds) {
        long totalMinutes = Math.max(seconds, 0L) / 60L;
        long hours = totalMinutes / 60L;
        long minutes = totalMinutes % 60L;
        return hours > 0L ? hours + "h " + minutes + "m" : minutes + "m";
    }



    /**
     * Focused session label.
     *
     * @param seconds duration in seconds
     * @return the text value
     */
    private static String focusedSessionLabel(long seconds) {
        long totalMinutes = Math.max(seconds, 0L) / 60L;
        long hours = totalMinutes / 60L;
        long minutes = totalMinutes % 60L;
        return hours > 0L ? hours + "h " + minutes + "m" : minutes + " min";
    }

    private static String formatXp(long xp) {
        return NumberFormat.getIntegerInstance(Locale.getDefault()).format(Math.max(xp, 0L));
    }



    /**
     * Session date.
     *
     * @param epochMillis the epoch millis
     * @return the text value
     */
    private static String sessionDate(long epochMillis) {
        return new SimpleDateFormat("d MMMM · HH:mm", Locale.getDefault())
                .format(new Date(epochMillis))
                .toUpperCase(Locale.getDefault());
    }



    /**
     * Text paint.
     *
     * @param context application context
     * @param fontRes the font res
     * @param sizePx the size px
     * @param color the color
     * @return the resulting value
     */
    private static Paint textPaint(Context context, int fontRes, float sizePx, int color) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTypeface(loadTypeface(context, fontRes));
        paint.setTextSize(sizePx);
        paint.setColor(color);
        paint.setSubpixelText(true);
        return paint;
    }



    /**
     * Loads typeface.
     *
     * @param context application context
     * @param fontRes the font res
     * @return the resulting value
     */
    private static Typeface loadTypeface(Context context, int fontRes) {
        try {
            Typeface typeface = ResourcesCompat.getFont(context, fontRes);
            return typeface != null ? typeface : Typeface.DEFAULT;
        } catch (RuntimeException error) {
            return Typeface.DEFAULT;
        }
    }

    private static int withAlpha(int color, float alphaFraction) {
        int alpha = (int) (Math.min(Math.max(alphaFraction, 0f), 1f) * 255f);
        return (color & 0x00FFFFFF) | (alpha << 24);
    }



    /**
     * Draws tracked.
     *
     * @param canvas the canvas
     * @param text text value
     * @param startX the start x
     * @param baseline the baseline
     * @param paint the paint
     * @param tracking the tracking
     */
    private static void drawTracked(
            Canvas canvas,
            String text,
            float startX,
            float baseline,
            Paint paint,
            float tracking
    ) {
        float x = startX;
        int index = 0;
        while (index < text.length()) {
            int end = Character.isHighSurrogate(text.charAt(index)) && index + 1 < text.length()
                    ? index + 2
                    : index + 1;
            canvas.drawText(text, index, end, x, baseline, paint);
            x += paint.measureText(text, index, end);
            index = end;
            if (index < text.length()) {
                x += tracking;
            }
        }
    }



    /**
     * Tracked width.
     *
     * @param text text value
     * @param paint the paint
     * @param tracking the tracking
     * @return the numeric result
     */
    private static float trackedWidth(String text, Paint paint, float tracking) {
        if (text.isEmpty()) {
            return 0f;
        }
        float width = 0f;
        int index = 0;
        while (index < text.length()) {
            int end = Character.isHighSurrogate(text.charAt(index)) && index + 1 < text.length()
                    ? index + 2
                    : index + 1;
            width += paint.measureText(text, index, end);
            index = end;
            if (index < text.length()) {
                width += tracking;
            }
        }
        return width;
    }



    /**
     * Draws tracked centered.
     *
     * @param canvas the canvas
     * @param text text value
     * @param centerX the center x
     * @param baseline the baseline
     * @param paint the paint
     * @param tracking the tracking
     */
    private static void drawTrackedCentered(
            Canvas canvas,
            String text,
            float centerX,
            float baseline,
            Paint paint,
            float tracking
    ) {
        float width = trackedWidth(text, paint, tracking);
        drawTracked(canvas, text, centerX - width / 2f, baseline, paint, tracking);
    }



    /**
     * Draws centered.
     *
     * @param canvas the canvas
     * @param text text value
     * @param centerX the center x
     * @param baseline the baseline
     * @param paint the paint
     */
    private static void drawCentered(
            Canvas canvas,
            String text,
            float centerX,
            float baseline,
            Paint paint
    ) {
        canvas.drawText(text, centerX - paint.measureText(text) / 2f, baseline, paint);
    }

    private static float baselineForCenter(Paint paint, float centerY) {
        Paint.FontMetrics metrics = paint.getFontMetrics();
        return centerY - (metrics.ascent + metrics.descent) / 2f;
    }



    /**
     * Color palette for share cards.
     */
    private static final class CardPalette {
        final int bg;
        final int accent;
        final int accentBright;
        final int textPrimary;
        final int textSecondary;
        final int textTertiary;
        final int hairline;

        final Paint wordmarkPaint;
        final Paint headerPaint;
        final Paint metaPaint;
        final Paint ringLabelPaint;
        final Paint ringValuePaint;
        final Paint statPaint;
        final Paint captionPaint;
        final Paint bottomPaint;
        final Paint footerPaint;



        /**
         * Creates a new CardPalette instance.
         *
         * @param context application context
         */
        CardPalette(Context context) {
            bg = ContextCompat.getColor(context, R.color.bg);
            accent = ContextCompat.getColor(context, R.color.accent);
            accentBright = ContextCompat.getColor(context, R.color.accentBright);
            textPrimary = ContextCompat.getColor(context, R.color.textPrimary);
            textSecondary = ContextCompat.getColor(context, R.color.textSecondary);
            textTertiary = ContextCompat.getColor(context, R.color.textTertiary);
            hairline = ContextCompat.getColor(context, R.color.hairline);

            wordmarkPaint = textPaint(context, R.font.inter_semibold, 38f, textPrimary);
            headerPaint = textPaint(context, R.font.inter_medium, 23f, textTertiary);
            metaPaint = textPaint(context, R.font.inter_medium, 25f, textSecondary);
            ringLabelPaint = textPaint(context, R.font.inter_medium, 21f, textTertiary);
            ringValuePaint = textPaint(context, R.font.inter_light, 128f, textPrimary);
            statPaint = textPaint(context, R.font.inter_light, 150f, textPrimary);
            captionPaint = textPaint(context, R.font.inter_medium, 26f, textSecondary);
            bottomPaint = textPaint(context, R.font.inter_regular, 29f, textSecondary);
            footerPaint = textPaint(context, R.font.inter_regular, 23f, textTertiary);
        }
    }
}
