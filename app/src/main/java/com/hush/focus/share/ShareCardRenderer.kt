package com.hush.focus.share

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.hush.focus.R
import com.hush.focus.data.local.Session
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/**
 * Quiet, local share cards rendered straight to a Canvas and handed to the
 * system share sheet through the app's cache FileProvider. No external image
 * libraries, no storage permission, nothing uploaded.
 */
object ShareCardRenderer {

    data class WeekShareData(
        val sessions: Int,
        val focusedSec: Long,
        val avgScore: Int,
        val bestStreak: Int,
        val level: Int,
        val xp: Long
    )

    fun shareWeekCard(context: Context, data: WeekShareData): Boolean {
        val uri = writeWeekCard(context, data) ?: return false
        return shareUri(context, uri)
    }

    fun shareSessionCard(context: Context, session: Session, level: Int, streak: Int): Boolean {
        val uri = writeSessionCard(context, session, level, streak) ?: return false
        return shareUri(context, uri)
    }

    fun writeWeekCard(context: Context, data: WeekShareData): Uri? = runCatching {
        val file = cardFile(context, "hush-week.png")
        val bitmap = renderWeekCard(context, data)
        try {
            writePng(bitmap, file)
        } finally {
            bitmap.recycle()
        }
        FileProvider.getUriForFile(context, fileProviderAuthority(context), file)
    }.getOrNull()

    fun writeSessionCard(
        context: Context,
        session: Session,
        level: Int,
        streak: Int
    ): Uri? = runCatching {
        val file = cardFile(context, "hush-session-${session.id}.png")
        val bitmap = renderSessionCard(context, session, level, streak)
        try {
            writePng(bitmap, file)
        } finally {
            bitmap.recycle()
        }
        FileProvider.getUriForFile(context, fileProviderAuthority(context), file)
    }.getOrNull()

    private fun renderWeekCard(context: Context, data: WeekShareData): Bitmap {
        val palette = CardPalette(context)
        val bitmap = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawBackdrop(canvas, palette)

        drawHeader(canvas, context, palette, context.getString(R.string.onb_share_this_week))

        val score = data.avgScore.coerceIn(0, 100)
        drawRing(
            canvas = canvas,
            palette = palette,
            progress = score / 100f,
            value = score.toString(),
            label = context.getString(R.string.onb_share_avg_score)
        )

        val level = data.level.coerceAtLeast(1)
        val meta = context.getString(
            R.string.onb_share_level_xp,
            level,
            formatXp(data.xp)
        )
        drawTrackedCentered(canvas, meta, CENTER_X, META_BASELINE, palette.metaPaint, 4f)

        drawStat(
            canvas = canvas,
            palette = palette,
            value = focusedLabel(data.focusedSec),
            caption = context.getString(R.string.onb_share_focused_week)
        )

        drawHairline(canvas, palette)

        val summary = context.getString(
            R.string.onb_share_sessions_streak,
            data.sessions.coerceAtLeast(0),
            data.bestStreak.coerceAtLeast(0)
        )
        drawCentered(canvas, summary, CENTER_X, BOTTOM_BASELINE, palette.bottomPaint)
        drawTrackedCentered(
            canvas,
            context.getString(R.string.onb_share_footer),
            CENTER_X,
            FOOTER_BASELINE,
            palette.footerPaint,
            2.5f
        )

        return bitmap
    }

    private fun renderSessionCard(
        context: Context,
        session: Session,
        level: Int,
        streak: Int
    ): Bitmap {
        val palette = CardPalette(context)
        val bitmap = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawBackdrop(canvas, palette)

        drawHeader(canvas, context, palette, context.getString(R.string.onb_share_focus_block))

        val score = session.score.coerceIn(0, 100)
        drawRing(
            canvas = canvas,
            palette = palette,
            progress = score / 100f,
            value = score.toString(),
            label = context.getString(R.string.onb_share_score)
        )

        val levelAndStreak = context.getString(
            R.string.onb_share_level_streak,
            level.coerceAtLeast(1),
            streak.coerceAtLeast(0)
        )
        drawTrackedCentered(
            canvas,
            levelAndStreak,
            CENTER_X,
            META_BASELINE,
            palette.metaPaint,
            4f
        )

        drawStat(
            canvas = canvas,
            palette = palette,
            value = focusedSessionLabel(session.faceDownSec.toLong()),
            caption = context.getString(R.string.onb_share_focused)
        )

        drawHairline(canvas, palette)

        drawTrackedCentered(
            canvas,
            sessionDate(session.startedAt),
            CENTER_X,
            BOTTOM_BASELINE,
            palette.bottomPaint,
            3f
        )
        drawTrackedCentered(
            canvas,
            context.getString(R.string.onb_share_planned, session.plannedSec.coerceAtLeast(0) / 60),
            CENTER_X,
            FOOTER_BASELINE,
            palette.footerPaint,
            2.5f
        )

        return bitmap
    }

    private fun drawBackdrop(canvas: Canvas, palette: CardPalette) {
        canvas.drawColor(palette.bg)
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                CENTER_X,
                RING_CENTER_Y - 4f,
                420f,
                intArrayOf(
                    withAlpha(palette.accent, 0.16f),
                    withAlpha(palette.accent, 0.035f),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(CENTER_X, RING_CENTER_Y - 4f, 420f, glowPaint)
    }

    private fun drawHeader(
        canvas: Canvas,
        context: Context,
        palette: CardPalette,
        rightLabel: String
    ) {
        drawTracked(
            canvas,
            context.getString(R.string.onb_wordmark),
            SIDE_MARGIN,
            HEADER_BASELINE,
            palette.wordmarkPaint,
            14f
        )
        val width = trackedWidth(rightLabel, palette.headerPaint, 4f)
        drawTracked(
            canvas,
            rightLabel,
            CARD_WIDTH - SIDE_MARGIN - width,
            HEADER_BASELINE,
            palette.headerPaint,
            4f
        )
    }

    private fun drawRing(
        canvas: Canvas,
        palette: CardPalette,
        progress: Float,
        value: String,
        label: String
    ) {
        val rect = RectF(
            CENTER_X - RING_RADIUS,
            RING_CENTER_Y - RING_RADIUS,
            CENTER_X + RING_RADIUS,
            RING_CENTER_Y + RING_RADIUS
        )
        val sweep = 360f * progress.coerceIn(0f, 1f)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = RING_STROKE
            strokeCap = Paint.Cap.ROUND
            color = palette.hairline
        }
        canvas.drawArc(rect, -90f, 360f, false, trackPaint)

        if (sweep > 0.25f) {
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = RING_STROKE * 2.4f
                strokeCap = Paint.Cap.ROUND
                color = withAlpha(palette.accent, 0.14f)
            }
            canvas.drawArc(rect, -90f, sweep, false, glowPaint)

            val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = RING_STROKE
                strokeCap = Paint.Cap.ROUND
                color = palette.accent
            }
            canvas.drawArc(rect, -90f, sweep, false, progressPaint)

            if (sweep < 359f) {
                val angle = Math.toRadians((-90.0 + sweep).toDouble())
                val headX = CENTER_X + RING_RADIUS * cos(angle).toFloat()
                val headY = RING_CENTER_Y + RING_RADIUS * sin(angle).toFloat()
                val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = palette.accentBright
                }
                canvas.drawCircle(headX, headY, RING_STROKE * 0.4f, headPaint)
            }
        }

        drawCentered(
            canvas,
            value,
            CENTER_X,
            baselineForCenter(palette.ringValuePaint, RING_CENTER_Y - 14f),
            palette.ringValuePaint
        )
        drawTrackedCentered(
            canvas,
            label,
            CENTER_X,
            RING_CENTER_Y + 94f,
            palette.ringLabelPaint,
            5f
        )
    }

    private fun drawStat(canvas: Canvas, palette: CardPalette, value: String, caption: String) {
        drawCentered(canvas, value, CENTER_X, STAT_BASELINE, palette.statPaint)
        drawTrackedCentered(canvas, caption, CENTER_X, CAPTION_BASELINE, palette.captionPaint, 5f)
    }

    private fun drawHairline(canvas: Canvas, palette: CardPalette) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.hairline
            strokeWidth = 1.5f
        }
        canvas.drawLine(SIDE_MARGIN, HAIRLINE_Y, CARD_WIDTH - SIDE_MARGIN, HAIRLINE_Y, paint)
    }

    private fun shareUri(context: Context, uri: Uri): Boolean = runCatching {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("hush-card", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(
            send,
            context.getString(R.string.share_chooser_title)
        ).apply {
            clipData = send.clipData
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        true
    }.getOrDefault(false)

    private fun cardFile(context: Context, name: String): File {
        val directory = File(context.cacheDir, "shared")
        if (!directory.exists()) directory.mkdirs()
        return File(directory, name)
    }

    private fun writePng(bitmap: Bitmap, file: File) {
        BufferedOutputStream(FileOutputStream(file)).use { output ->
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                "Could not encode the share card"
            }
        }
    }

    private fun fileProviderAuthority(context: Context): String =
        "${context.packageName}.fileprovider"

    private fun focusedLabel(seconds: Long): String {
        val totalMinutes = seconds.coerceAtLeast(0L) / 60L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return if (hours > 0L) "${hours}h ${minutes}m" else "${minutes}m"
    }

    private fun focusedSessionLabel(seconds: Long): String {
        val totalMinutes = seconds.coerceAtLeast(0L) / 60L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return if (hours > 0L) "${hours}h ${minutes}m" else "${minutes} min"
    }

    private fun formatXp(xp: Long): String =
        NumberFormat.getIntegerInstance(Locale.getDefault()).format(xp.coerceAtLeast(0L))

    private fun sessionDate(epochMillis: Long): String =
        SimpleDateFormat("d MMMM · HH:mm", Locale.getDefault())
            .format(Date(epochMillis))
            .uppercase(Locale.getDefault())

    private const val CARD_WIDTH = 1080
    private const val CARD_HEIGHT = 1350
    private const val CENTER_X = 540f
    private const val SIDE_MARGIN = 90f
    private const val HEADER_BASELINE = 122f
    private const val RING_CENTER_Y = 396f
    private const val RING_RADIUS = 164f
    private const val RING_STROKE = 18f
    private const val META_BASELINE = 638f
    private const val STAT_BASELINE = 860f
    private const val CAPTION_BASELINE = 922f
    private const val HAIRLINE_Y = 1058f
    private const val BOTTOM_BASELINE = 1142f
    private const val FOOTER_BASELINE = 1236f
}

/** Convenient top-level alias for callers that prefer to import the data class directly. */
typealias WeekShareData = ShareCardRenderer.WeekShareData

private class CardPalette(context: Context) {
    val bg: Int = ContextCompat.getColor(context, R.color.bg)
    val accent: Int = ContextCompat.getColor(context, R.color.accent)
    val accentBright: Int = ContextCompat.getColor(context, R.color.accentBright)
    val textPrimary: Int = ContextCompat.getColor(context, R.color.textPrimary)
    val textSecondary: Int = ContextCompat.getColor(context, R.color.textSecondary)
    val textTertiary: Int = ContextCompat.getColor(context, R.color.textTertiary)
    val hairline: Int = ContextCompat.getColor(context, R.color.hairline)

    val wordmarkPaint = textPaint(context, R.font.inter_semibold, 38f, textPrimary)
    val headerPaint = textPaint(context, R.font.inter_medium, 23f, textTertiary)
    val metaPaint = textPaint(context, R.font.inter_medium, 25f, textSecondary)
    val ringLabelPaint = textPaint(context, R.font.inter_medium, 21f, textTertiary)
    val ringValuePaint = textPaint(context, R.font.inter_light, 128f, textPrimary)
    val statPaint = textPaint(context, R.font.inter_light, 150f, textPrimary)
    val captionPaint = textPaint(context, R.font.inter_medium, 26f, textSecondary)
    val bottomPaint = textPaint(context, R.font.inter_regular, 29f, textSecondary)
    val footerPaint = textPaint(context, R.font.inter_regular, 23f, textTertiary)
}

private fun textPaint(context: Context, fontRes: Int, sizePx: Float, color: Int): Paint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = loadTypeface(context, fontRes)
        textSize = sizePx
        this.color = color
        isSubpixelText = true
    }

private fun loadTypeface(context: Context, fontRes: Int): Typeface =
    runCatching { ResourcesCompat.getFont(context, fontRes) }.getOrNull() ?: Typeface.DEFAULT

private fun withAlpha(color: Int, alphaFraction: Float): Int {
    val alpha = (alphaFraction.coerceIn(0f, 1f) * 255f).toInt()
    return (color and 0x00FFFFFF) or (alpha shl 24)
}

private fun drawTracked(
    canvas: Canvas,
    text: String,
    startX: Float,
    baseline: Float,
    paint: Paint,
    tracking: Float
) {
    var x = startX
    var index = 0
    while (index < text.length) {
        val end = if (Character.isHighSurrogate(text[index]) && index + 1 < text.length) {
            index + 2
        } else {
            index + 1
        }
        canvas.drawText(text, index, end, x, baseline, paint)
        x += paint.measureText(text, index, end)
        index = end
        if (index < text.length) x += tracking
    }
}

private fun trackedWidth(text: String, paint: Paint, tracking: Float): Float {
    if (text.isEmpty()) return 0f
    var width = 0f
    var index = 0
    while (index < text.length) {
        val end = if (Character.isHighSurrogate(text[index]) && index + 1 < text.length) {
            index + 2
        } else {
            index + 1
        }
        width += paint.measureText(text, index, end)
        index = end
        if (index < text.length) width += tracking
    }
    return width
}

private fun drawTrackedCentered(
    canvas: Canvas,
    text: String,
    centerX: Float,
    baseline: Float,
    paint: Paint,
    tracking: Float
) {
    val width = trackedWidth(text, paint, tracking)
    drawTracked(canvas, text, centerX - width / 2f, baseline, paint, tracking)
}

private fun drawCentered(
    canvas: Canvas,
    text: String,
    centerX: Float,
    baseline: Float,
    paint: Paint
) {
    canvas.drawText(text, centerX - paint.measureText(text) / 2f, baseline, paint)
}

private fun baselineForCenter(paint: Paint, centerY: Float): Float {
    val metrics = paint.fontMetrics
    return centerY - (metrics.ascent + metrics.descent) / 2f
}
