package org.navgurukul.sainik

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import java.io.File
import java.io.IOException

/**
 * What goes on a shared picture. Only app content and scores: never a child's name, photo or voice.
 * [body] is drawn line by line, so a table or a score breakdown stays readable.
 */
data class Card(val title: String, val body: List<String>, val footer: String)

/** Draws a card and opens the phone's share menu. WhatsApp opens directly when it's installed and [whatsApp] is set. */
object ShareCard {
    const val W = 1080
    const val H = 1350

    /** The app's Play page, untagged so the link stays easy to read. */
    fun playLink(ctx: Context) = "https://play.google.com/store/apps/details?id=${ctx.packageName}"

    /** The text sent with the picture: the child's line, a line about the app, and its Play link. */
    fun message(ctx: Context, text: String, lang: String) =
        "$text\n" + (if (lang == "hi") "सैनिक स्कूल और नवोदय की तैयारी का मुफ़्त ऐप:" else "Free app to prepare for Sainik School and Navodaya:") +
            "\n${playLink(ctx)}"

    fun share(ctx: Context, card: Card, text: String, lang: String, whatsApp: Boolean = true): Boolean {
        val send = Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_TEXT, message(ctx, text, lang))
        try {
            val uri = save(ctx, card)
            send.setType("image/png").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            send.clipData = ClipData.newRawUri("", uri)
        } catch (e: IOException) {
            send.type = "text/plain" // the phone is full: share the words and the link
        }
        if (whatsApp && open(ctx, Intent(send).setPackage("com.whatsapp"))) return true
        return open(ctx, Intent.createChooser(send, null))
    }

    /** Opens a page in the Play Store app (this app's own, unless [query] names another), or in the browser if Play isn't there. */
    fun openPlay(ctx: Context, query: String = "id=${ctx.packageName}") {
        val store = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?$query")).setPackage("com.android.vending")
        if (!open(ctx, store)) open(ctx, Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?$query")))
    }

    fun open(ctx: Context, intent: Intent) = try {
        ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        false
    }

    private fun save(ctx: Context, card: Card): Uri {
        val dir = File(ctx.cacheDir, "share").apply { mkdirs() }
        val file = File(dir, "card.png")
        val picture = draw(ctx, card)
        file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
        picture.recycle()
        return FileProvider.getUriForFile(ctx, "${ctx.packageName}.share", file)
    }

    fun draw(ctx: Context, card: Card): Bitmap {
        val bitmap = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(ctx.getColor(R.color.purple))
        val panel = RectF(60f, 60f, W - 60f, H - 190f)
        canvas.drawRoundRect(panel, 64f, 64f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() })
        val heavy = font(ctx, R.font.baloo2_extrabold)
        val plain = font(ctx, R.font.baloo2_bold)

        val title = block(card.title, paint(0xFF7E3CBE.toInt(), 88f, heavy), W - 220, 2)
        canvas.at(110f, 110f) { title.draw(this) }
        val top = 110f + title.height + 30f
        // Long lists shrink to fit rather than run off the card.
        var size = 66f
        var body = block(card.body.joinToString("\n"), paint(0xFF262626.toInt(), size, plain), W - 220, MAX_LINES)
        while (top + body.height > panel.bottom - 30f && size > 26f) {
            size -= 4f
            body = block(card.body.joinToString("\n"), paint(0xFF262626.toInt(), size, plain), W - 220, MAX_LINES)
        }
        val space = panel.bottom - top - body.height
        canvas.at(110f, top + maxOf(0f, space / 2 - 20f)) { body.draw(this) }

        val footer = block(card.footer, paint(0xFFFFFFFF.toInt(), 50f, heavy), W - 140, 2)
        canvas.at(70f, H - 95f - footer.height / 2f) { footer.draw(this) }
        return bitmap
    }

    private const val MAX_LINES = 40

    private fun font(ctx: Context, id: Int): Typeface = ResourcesCompat.getFont(ctx, id) ?: Typeface.DEFAULT_BOLD

    private fun paint(colour: Int, size: Float, face: Typeface) =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = colour; textSize = size; typeface = face }

    private fun block(text: String, paint: TextPaint, width: Int, lines: Int) =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_CENTER).setMaxLines(lines).setEllipsize(TextUtils.TruncateAt.END).build()

    private inline fun Canvas.at(x: Float, y: Float, draw: Canvas.() -> Unit) {
        save(); translate(x, y); draw(); restore()
    }
}
