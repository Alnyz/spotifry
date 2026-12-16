package com.spotifry.music.ui.profile

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.spotifry.music.R
import com.spotifry.music.data.FrameId
import com.spotifry.music.ui.components.blurOf
import com.spotifry.music.ui.share.CardBackground
import com.spotifry.music.ui.share.CardInk
import com.spotifry.music.ui.share.cardInk
import com.spotifry.music.ui.share.drawWatermark
import java.time.format.DateTimeFormatter
import java.util.Locale

// sizes in px on the 1080 x 1920 picture, as in design/profile-card/share.html
private const val W = 1080f
private const val H = 1920f
private const val SIDE = 86f
private const val INNER = W - 2 * SIDE
private const val AVATAR_TOP = 450f
private const val AVATAR = 260f

/** Where each row of the picture starts (null: the row is left out), and the text laid out to fit. */
internal class ProfilePictureLayout(
    val sans: Typeface?, val serif: Typeface?,
    val name: Float?, val nameSize: Float,
    val line: Float?, val lineText: String?,
    val bio: Float?, val bioText: StaticLayout?, val bioBottom: Float,
    val stats: Float, val repeat: Float?, val covers: Float?, val bottom: Float,
)

private fun textPaint(font: Typeface?, size: Float, weight: Int, spacing: Float = 0f, extra: String = "") = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
    typeface = font; textSize = size; letterSpacing = spacing
    if (android.os.Build.VERSION.SDK_INT >= 26) fontVariationSettings = "'wght' $weight$extra"
}
private fun namePaint(font: Typeface?, size: Float) = textPaint(font, size, 600, -.01f, ", 'opsz' 28")
private fun bioPaint(font: Typeface?) = textPaint(font, 46f, 400)
/** CSS's `line-height: normal` for the body font. */
private const val NORMAL = 1.2f

internal fun profilePictureLayout(context: Context, state: ProfileState): ProfilePictureLayout {
    val sans = ResourcesCompat.getFont(context, R.font.albertsans)
    val serif = ResourcesCompat.getFont(context, R.font.bodonimoda)
    var y = AVATAR_TOP + AVATAR
    fun row(gap: Float, height: Float): Float = (y + gap).also { y = it + height }

    // a long name gets smaller until it fits on one line
    val wide = if (state.name.isEmpty()) 0f else namePaint(serif, 150f).measureText(state.name)
    val nameSize = if (wide > INNER) 150f * INNER / wide else 150f
    val name = if (state.name.isEmpty()) null else row(34f, nameSize)
    val since = state.since
    val lineText = if (state.title != null && since != null) "${state.title} · since ${since.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))}" else null
    val line = lineText?.let { row(16f, 44f * NORMAL) }
    @SuppressLint("WrongConstant") // Layout.BREAK_STRATEGY_BALANCED equals LineBreaker.BREAK_STRATEGY_BALANCED, which needs API 29
    val bioText = state.bio.takeIf { it.isNotBlank() }?.let { b ->
        val p = bioPaint(sans)
        val natural = p.fontMetrics.let { it.descent - it.ascent }
        StaticLayout.Builder.obtain(b, 0, b.length, p, 860)
            .setMaxLines(3).setEllipsize(TextUtils.TruncateAt.END).setIncludePad(false)
            .setLineSpacing(1.32f * p.textSize - natural, 1f).setBreakStrategy(Layout.BREAK_STRATEGY_BALANCED).build()
    }
    val bio = bioText?.let { row(40f, it.height.toFloat()) }
    val bioBottom = y
    val stats = row(64f, 78f + 36f * NORMAL)
    val songs = state.topSongs.isNotEmpty()
    val repeat = if (songs) row(70f, 36f * NORMAL) else null
    val covers = if (songs) row(22f, (INNER - 60f) / 3 + 16f + 36f * NORMAL) else null
    return ProfilePictureLayout(sans, serif, name, nameSize, line, lineText, bio, bioText, bioBottom, stats, repeat, covers, y)
}

/**
 * The profile as a 1080 x 1920 picture, drawn the way design/profile-card/share.html's `.pic` is: banner, photo and badges,
 * name, title line, bio, four numbers and the top three songs. Looks the same in every app theme.
 * [tint] is the banner's colour; "From banner" ([CardBackground.COVER]) with no banner uses the accent. [covers]: the top songs' art.
 */
@SuppressLint("DiscouragedApi") // the pin names are built from BadgeId.art, checked by BadgeArtTest
fun drawProfilePicture(
    context: Context, state: ProfileState, photo: Bitmap?, banner: Bitmap?, bg: CardBackground, tint: Color?, accent: Color,
    covers: List<Bitmap?> = emptyList(),
): Bitmap {
    val back = if (bg == CardBackground.COVER && banner == null) CardBackground.ACCENT else bg
    // the mockup's banner veil ends 60% of the way to black, deeper than the song pictures'
    val ink = cardInk(back, tint, accent).let { if (back == CardBackground.COVER) it.copy(bottom = lerp(it.top, Color.Black, .6f)) else it }
    val l = profilePictureLayout(context, state)
    val out = Bitmap.createBitmap(W.toInt(), H.toInt(), Bitmap.Config.ARGB_8888)
    val c = Canvas(out)
    c.drawRect(0f, 0f, W, H, Paint().apply { shader = LinearGradient(0f, 0f, 0f, H, ink.top.toArgb(), ink.bottom.toArgb(), Shader.TileMode.CLAMP) })
    if (back == CardBackground.COVER && banner != null) {
        // the whole page: the banner blurred under a veil of its colour, then the banner itself at the top
        drawCropped(c, blurOf(banner), RectF(0f, 0f, W, H), 0f)
        c.drawRect(0f, 0f, W, H, Paint().apply { shader = LinearGradient(0f, 0f, 0f, H, ink.top.copy(alpha = .8f).toArgb(), ink.bottom.copy(alpha = .92f).toArgb(), Shader.TileMode.CLAMP) })
        drawBanner(c, banner, ink)
    }
    drawWatermark(c, l.sans, W / 20, SIDE, SIDE, ink)

    // the photo in a ring of the background's colour; no photo: the name's first letter
    val cx = SIDE + AVATAR / 2
    val cy = AVATAR_TOP + AVATAR / 2
    if (state.frame == FrameId.NONE) c.drawCircle(cx, cy, AVATAR / 2 + 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink.top.toArgb() })
    val disc = RectF(SIDE, AVATAR_TOP, SIDE + AVATAR, AVATAR_TOP + AVATAR)
    if (photo != null) drawCropped(c, photo, disc, AVATAR / 2)
    else {
        c.drawCircle(cx, cy, AVATAR / 2, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink.text.copy(alpha = .14f).toArgb() })
        if (state.name.isNotEmpty()) {
            val p = textPaint(l.sans, 120f, 700).apply { color = ink.text.toArgb(); textAlign = Paint.Align.CENTER }
            c.drawText(state.name.first().uppercase(), cx, cy - (p.descent() + p.ascent()) / 2, p)
        }
    }
    // the chosen frame, still (time 0), on top of the photo and outside its clip; none keeps the ring above. 3 px per dp: the ring's 12 px is 4 dp
    if (state.frame != FrameId.NONE) {
        CanvasDrawScope().draw(Density(3f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(c), Size(W, H)) {
            drawFrame(state.frame, Offset(cx, cy), AVATAR / 2, accent, ink.text, ink.top, 0f)
        }
    }

    // earned pins, newest first, right-aligned along the photo's bottom; the light set when the text is dark
    val light = ink.text.luminance() < .5f
    var px = W - SIDE - 80f
    for (b in state.earned.take(6)) {
        val id = context.resources.getIdentifier("badge_${b.id.art}${if (light) "_light" else ""}", "drawable", context.packageName)
        ContextCompat.getDrawable(context, id)?.apply { setBounds(px.toInt(), (AVATAR_TOP + AVATAR - 88f).toInt(), (px + 80f).toInt(), (AVATAR_TOP + AVATAR - 8f).toInt()); draw(c) }
        px -= 94f
    }

    fun text(s: String, p: TextPaint, x: Float, top: Float, lineHeight: Float) =
        c.drawText(s, x, top + (lineHeight - (p.descent() - p.ascent())) / 2 - p.ascent(), p)

    l.name?.let { text(state.name, namePaint(l.serif, l.nameSize).apply { color = ink.text.toArgb() }, SIDE, it, l.nameSize) }
    if (l.line != null && l.lineText != null) {
        val p = textPaint(l.sans, 44f, 400).apply { color = ink.soft.toArgb() }
        text(TextUtils.ellipsize(l.lineText, p, INNER, TextUtils.TruncateAt.END).toString(), p, SIDE, l.line, 44f * NORMAL)
    }
    if (l.bio != null && l.bioText != null) {
        l.bioText.paint.color = ink.text.toArgb()
        c.save(); c.translate(SIDE, l.bio); l.bioText.draw(c); c.restore()
    }

    // four numbers spread across the width, each over its word
    val big = textPaint(l.sans, 78f, 700, -.03f).apply { color = ink.text.toArgb() }
    val word = textPaint(l.sans, 36f, 400).apply { color = ink.soft.toArgb() }
    val cols = listOf(state.plays to "plays", state.songs to "songs", state.artists to "artists", state.daysPlayed to "days").map { (n, w) -> num(n) to w }
    val widths = cols.map { (n, w) -> maxOf(big.measureText(n), word.measureText(w)) }
    val gap = (INNER - widths.sum()) / 3
    var x = SIDE
    cols.forEachIndexed { i, (n, w) ->
        text(n, big, x, l.stats, 78f)
        text(w, word, x, l.stats + 78f, 36f * NORMAL)
        x += widths[i] + gap
    }

    if (l.repeat != null && l.covers != null) {
        text("On repeat", textPaint(l.sans, 36f, 600).apply { color = ink.soft.toArgb() }, SIDE, l.repeat, 36f * NORMAL)
        val size = (INNER - 60f) / 3
        val title = textPaint(l.sans, 36f, 700).apply { color = ink.text.toArgb() }
        val tile = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink.text.copy(alpha = .14f).toArgb() }
        state.topSongs.take(3).forEachIndexed { i, t ->
            val r = RectF(SIDE + i * (size + 30f), l.covers, SIDE + i * (size + 30f) + size, l.covers + size)
            covers.getOrNull(i)?.let { drawCropped(c, it, r, 28f) } ?: c.drawRoundRect(r, 28f, 28f, tile)
            text(TextUtils.ellipsize(t.song.title, title, size, TextUtils.TruncateAt.END).toString(), title, r.left, r.bottom + 16f, 36f * NORMAL)
        }
    }
    return out
}

/** The middle of [b] cut to [r]'s shape and drawn there with rounded corners. */
private fun drawCropped(c: Canvas, b: Bitmap, r: RectF, radius: Float) {
    val k = maxOf(r.width() / b.width, r.height() / b.height)
    val sw = r.width() / k
    val sh = r.height() / k
    val src = Rect(((b.width - sw) / 2).toInt(), ((b.height - sh) / 2).toInt(), ((b.width + sw) / 2).toInt(), ((b.height + sh) / 2).toInt())
    c.save()
    c.clipPath(Path().apply { addRoundRect(r, radius, radius, Path.Direction.CW) })
    c.drawBitmap(b, src, r, Paint(Paint.FILTER_BITMAP_FLAG))
    c.restore()
}

/** The banner across the top 700 px, darkened at the top for the watermark and fading into the background from halfway down. */
private fun drawBanner(c: Canvas, banner: Bitmap, ink: CardInk) {
    val h = 700f
    c.saveLayer(0f, 0f, W, h, null)
    drawCropped(c, banner, RectF(0f, 0f, W, h), 0f)
    // the clear stops keep their neighbour's colour, so the fades don't pass through grey
    c.drawRect(0f, 0f, W, h, Paint().apply {
        shader = LinearGradient(0f, 0f, 0f, h, intArrayOf(Color.Black.copy(alpha = .28f).toArgb(), Color.Black.copy(alpha = 0f).toArgb(), ink.top.copy(alpha = 0f).toArgb(), ink.top.copy(alpha = .85f).toArgb()),
            floatArrayOf(0f, .26f, .45f, 1f), Shader.TileMode.CLAMP)
    })
    c.drawRect(0f, 0f, W, h, Paint().apply {
        shader = LinearGradient(0f, h / 2, 0f, h, android.graphics.Color.BLACK, android.graphics.Color.TRANSPARENT, Shader.TileMode.CLAMP)
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
    })
    c.restore()
}
