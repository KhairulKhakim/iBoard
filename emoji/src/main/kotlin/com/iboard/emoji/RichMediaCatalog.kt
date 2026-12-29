package com.iboard.emoji

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import java.io.File
import java.io.FileOutputStream

enum class RichMediaType {
    STICKER,
    GIF_EXPRESSION
}

data class RichMediaItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val keywords: List<String>,
    val badgeText: String,
    val fallbackText: String,
    val accentHex: String,
    val type: RichMediaType
)

/**
 * Provides legally self-contained local vector stickers & animated-style reaction cards
 * (rendered to PNG for Android commitContent() when apps support rich media, with clean
 * text/kaomoji fallback otherwise), plus an optional external provider interface.
 */
interface ExternalGifProvider {
    suspend fun searchGifs(query: String): List<RichMediaItem>
}

object LocalMediaCatalog {

    val stickers: List<RichMediaItem> = listOf(
        RichMediaItem("stk_ok", "Oke Siap!", "Thumbs Up", listOf("ok", "oke", "siap", "yes", "good"), "👍", "👍 Oke Siap!", "#007AFF", RichMediaType.STICKER),
        RichMediaItem("stk_makasih", "Makasih!", "Thank You", listOf("thanks", "makasih", "terima kasih", "thank"), "🙏", "🙏 Makasih banyak!", "#34C759", RichMediaType.STICKER),
        RichMediaItem("stk_semangat", "Semangat!", "Keep Going", listOf("semangat", "fight", "go", "work"), "💪", "💪 Semangat!", "#FF9500", RichMediaType.STICKER),
        RichMediaItem("stk_love", "Sayang Kamu", "With Love", listOf("love", "cinta", "sayang", "heart"), "❤️", "❤️ Love!", "#FF2D55", RichMediaType.STICKER),
        RichMediaItem("stk_haha", "Ngakak!", "LOL", listOf("haha", "lol", "wkwk", "laugh", "ngakak"), "😂", "😂 Wkwkwk!", "#AF52DE", RichMediaType.STICKER),
        RichMediaItem("stk_otw", "OTW!", "On The Way", listOf("otw", "jalan", "way", "coming"), "🚀", "🚀 OTW!", "#5856D6", RichMediaType.STICKER),
        RichMediaItem("stk_pagi", "Selamat Pagi", "Good Morning", listOf("pagi", "morning", "sun"), "☀️", "☀️ Selamat Pagi!", "#FFCC00", RichMediaType.STICKER),
        RichMediaItem("stk_malam", "Selamat Malam", "Good Night", listOf("malam", "night", "sleep", "tidur"), "🌙", "🌙 Selamat Malam!", "#1C1C1E", RichMediaType.STICKER)
    )

    val gifReactions: List<RichMediaItem> = listOf(
        RichMediaItem("gif_clap", "Applause", "Reaction", listOf("clap", "bravo", "keren", "mantap"), "👏", "(ﾉ◕ヮ◕)ﾉ*:･ﾟ✧ Mantap!", "#007AFF", RichMediaType.GIF_EXPRESSION),
        RichMediaItem("gif_hug", "Sending Hug", "Reaction", listOf("hug", "peluk", "love", "care"), "🫂", "(っ´▽`)っ *peluk*", "#FF2D55", RichMediaType.GIF_EXPRESSION),
        RichMediaItem("gif_shrug", "Dunno", "Reaction", listOf("shrug", "entah", "dunno", "apa"), "🤷", "¯\\_(ツ)_/¯", "#8E8E93", RichMediaType.GIF_EXPRESSION),
        RichMediaItem("gif_tableflip", "Shocked", "Reaction", listOf("flip", "angry", "kaget", "marah"), "🤯", "(╯°□°)╯︵ ┻━┻", "#FF3B30", RichMediaType.GIF_EXPRESSION),
        RichMediaItem("gif_coffee", "Coffee Time", "Mood", listOf("coffee", "kopi", "break", "ngopi"), "☕", "☕ Ngopi dulu yuk!", "#A2845E", RichMediaType.GIF_EXPRESSION),
        RichMediaItem("gif_party", "Celebrate", "Mood", listOf("party", "pesta", "selamat", "congrats"), "🎉", "ヽ(^o^)ノ Selamat!!", "#34C759", RichMediaType.GIF_EXPRESSION)
    )

    fun search(type: RichMediaType, query: String): List<RichMediaItem> {
        val list = if (type == RichMediaType.STICKER) stickers else gifReactions
        val q = query.trim().lowercase()
        if (q.isEmpty()) return list
        return list.filter { item ->
            item.title.lowercase().contains(q) ||
                item.keywords.any { it.contains(q) }
        }
    }

    /**
     * Renders a crisp local PNG sticker file in app cache so commitContent() works offline.
     */
    fun renderStickerPng(context: Context, item: RichMediaItem): File {
        val dir = File(context.cacheDir, "iboard_stickers").apply { mkdirs() }
        val file = File(dir, "${item.id}.png")
        if (file.exists() && file.length() > 0) return file

        val size = 384
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(item.accentHex)
        }
        val rect = RectF(16f, 16f, size - 16f, size - 16f)
        canvas.drawRoundRect(rect, 64f, 64f, bgPaint)

        val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 136f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(item.badgeText, size / 2f, size * 0.48f, emojiPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 42f
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(item.title, size / 2f, size * 0.78f, titlePaint)

        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bmp.recycle()
        return file
    }
}
