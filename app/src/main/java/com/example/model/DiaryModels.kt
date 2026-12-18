package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.IvoryCover
import com.example.ui.theme.IvoryFoil
import com.example.ui.theme.IvorySpine
import com.example.ui.theme.MahoganyCover
import com.example.ui.theme.MahoganyFoil
import com.example.ui.theme.MahoganySpine
import com.example.ui.theme.MidnightCover
import com.example.ui.theme.MidnightFoil
import com.example.ui.theme.MidnightSpine
import com.example.ui.theme.PaperCreamRuled
import com.example.ui.theme.PaperDottedIvory
import com.example.ui.theme.PaperVintageGrid
import com.example.ui.theme.PaperWarmBlank
import com.example.ui.theme.SageCover
import com.example.ui.theme.SageFoil
import com.example.ui.theme.SageSpine
import com.example.ui.theme.TerracottaCover
import com.example.ui.theme.TerracottaFoil
import com.example.ui.theme.TerracottaSpine
import org.json.JSONArray
import org.json.JSONObject

enum class CoverStyle(
    val displayName: String,
    val coverColor: Color,
    val spineColor: Color,
    val foilColor: Color
) {
    CLASSIC_MAHOGANY("Classic Mahogany", MahoganyCover, MahoganySpine, MahoganyFoil),
    SAGE_LINEN("Botanical Sage", SageCover, SageSpine, SageFoil),
    MIDNIGHT_VELVET("Midnight Velvet", MidnightCover, MidnightSpine, MidnightFoil),
    TERRACOTTA_SUEDE("Terracotta Suede", TerracottaCover, TerracottaSpine, TerracottaFoil),
    IVORY_PARCHMENT("Ivory Parchment", IvoryCover, IvorySpine, IvoryFoil);

    companion object {
        fun fromRaw(raw: String): CoverStyle =
            entries.firstOrNull { it.name == raw } ?: CLASSIC_MAHOGANY
    }
}

enum class PaperStyle(
    val displayName: String,
    val paperColor: Color
) {
    CREAM_RULED("Cream Ruled", PaperCreamRuled),
    WARM_BLANK("Warm Blank", PaperWarmBlank),
    VINTAGE_GRID("Vintage Grid", PaperVintageGrid),
    DOTTED_IVORY("Dotted Ivory", PaperDottedIvory);

    companion object {
        fun fromRaw(raw: String): PaperStyle =
            entries.firstOrNull { it.name == raw } ?: CREAM_RULED
    }
}

enum class EntryFontStyle(val displayName: String) {
    SERIF("Literary Serif"),
    HANDWRITING("Handwritten"),
    SANS("Modern Sans");

    companion object {
        fun fromRaw(raw: String): EntryFontStyle =
            entries.firstOrNull { it.name == raw } ?: SERIF
    }
}

enum class AmbientTrack(val displayName: String, val emoji: String) {
    NONE("Silent", "🔇"),
    RAIN("Soft Rain", "🌧️"),
    FIREPLACE("Hearth Fire", "🔥"),
    FOREST("Forest Wind", "🌲"),
    NIGHT_CRICKETS("Night Garden", "🌙");

    companion object {
        fun fromRaw(raw: String?): AmbientTrack =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class DarkModePreference(val displayName: String) {
    SYSTEM("System"),
    LIGHT("Daylight Paper"),
    DARK("Espresso Study");

    companion object {
        fun fromRaw(raw: String): DarkModePreference =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

data class MoodOption(
    val emoji: String,
    val label: String,
    val tintHex: Long
)

object MoodCatalog {
    val all = listOf(
        MoodOption("☀️", "Joyful", 0xFFF5D57A),
        MoodOption("🌿", "Calm", 0xFF9AC2A0),
        MoodOption("🤎", "Grateful", 0xFFD9A384),
        MoodOption("✨", "Inspired", 0xFFD4B5F2),
        MoodOption("🫧", "Thoughtful", 0xFF9EC3DC),
        MoodOption("🍂", "Nostalgic", 0xFFE3B178),
        MoodOption("🌙", "Tired", 0xFF9AA3BD),
        MoodOption("🌧️", "Heavy", 0xFFAAB4BC)
    )
}

object StickerCatalog {
    val all = listOf(
        "🌸", "🌿", "🍂", "⭐", "🌙", "☕",
        "📖", "✉️", "📷", "🎵", "🕯️", "🦋",
        "🌊", "🏔️", "❤️", "✨", "🎀", "🖋️"
    )
}

data class VoiceNoteItem(
    val id: String,
    val filePath: String,
    val durationMs: Long,
    val label: String,
    val createdAtMillis: Long
)

data class DoodlePoint(
    val x: Float,
    val y: Float
)

data class DoodleStroke(
    val colorArgb: Long,
    val strokeWidth: Float,
    val isHighlighter: Boolean,
    val points: List<DoodlePoint>
)

data class StickerItem(
    val id: String,
    val emoji: String,
    val xNorm: Float,
    val yNorm: Float,
    val scale: Float = 1f
)

data class Diary(
    val id: String,
    val title: String,
    val subtitle: String,
    val coverStyle: CoverStyle,
    val paperStyle: PaperStyle,
    val hasPinLock: Boolean,
    val pinHash: String,
    val sortOrder: Int,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

data class DiaryEntry(
    val id: String,
    val diaryId: String,
    val dateKey: String,
    val title: String,
    val bodyText: String,
    val moodEmoji: String,
    val moodLabel: String,
    val fontStyle: EntryFontStyle,
    val fontSizeSp: Int,
    val bookmarked: Boolean,
    val capsuleLocked: Boolean,
    val capsuleUnlockDate: String?,
    val photoPaths: List<String>,
    val voiceNotes: List<VoiceNoteItem>,
    val doodleStrokes: List<DoodleStroke>,
    val stickers: List<StickerItem>,
    val ambientTrack: AmbientTrack,
    val aiSummary: String?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    val hasMeaningfulContent: Boolean
        get() = title.isNotBlank() ||
            bodyText.isNotBlank() ||
            moodEmoji.isNotBlank() ||
            photoPaths.isNotEmpty() ||
            voiceNotes.isNotEmpty() ||
            doodleStrokes.isNotEmpty() ||
            stickers.isNotEmpty()
}

object EntryJsonCodec {
    fun encodeStringList(items: List<String>): String {
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        return arr.toString()
    }

    fun decodeStringList(json: String): List<String> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { idx -> arr.optString(idx).takeIf { it.isNotBlank() } }
        }.getOrDefault(emptyList())
    }

    fun encodeVoiceNotes(items: List<VoiceNoteItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("filePath", item.filePath)
                    put("durationMs", item.durationMs)
                    put("label", item.label)
                    put("createdAtMillis", item.createdAtMillis)
                }
            )
        }
        return arr.toString()
    }

    fun decodeVoiceNotes(json: String): List<VoiceNoteItem> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                val path = obj.optString("filePath")
                if (path.isBlank()) return@mapNotNull null
                VoiceNoteItem(
                    id = obj.optString("id", "vn_$idx"),
                    filePath = path,
                    durationMs = obj.optLong("durationMs", 0L),
                    label = obj.optString("label", "Voice Note"),
                    createdAtMillis = obj.optLong("createdAtMillis", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun encodeDoodleStrokes(strokes: List<DoodleStroke>): String {
        val arr = JSONArray()
        strokes.forEach { stroke ->
            val ptsArr = JSONArray()
            stroke.points.forEach { pt ->
                ptsArr.put(
                    JSONObject().apply {
                        put("x", pt.x.toDouble())
                        put("y", pt.y.toDouble())
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("colorArgb", stroke.colorArgb)
                    put("strokeWidth", stroke.strokeWidth.toDouble())
                    put("isHighlighter", stroke.isHighlighter)
                    put("points", ptsArr)
                }
            )
        }
        return arr.toString()
    }

    fun decodeDoodleStrokes(json: String): List<DoodleStroke> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                val ptsArr = obj.optJSONArray("points") ?: return@mapNotNull null
                val pts = (0 until ptsArr.length()).mapNotNull { pIdx ->
                    val pObj = ptsArr.optJSONObject(pIdx) ?: return@mapNotNull null
                    DoodlePoint(
                        x = pObj.optDouble("x", 0.0).toFloat(),
                        y = pObj.optDouble("y", 0.0).toFloat()
                    )
                }
                if (pts.isEmpty()) return@mapNotNull null
                DoodleStroke(
                    colorArgb = obj.optLong("colorArgb", 0xFF231A16),
                    strokeWidth = obj.optDouble("strokeWidth", 5.0).toFloat(),
                    isHighlighter = obj.optBoolean("isHighlighter", false),
                    points = pts
                )
            }
        }.getOrDefault(emptyList())
    }

    fun encodeStickers(stickers: List<StickerItem>): String {
        val arr = JSONArray()
        stickers.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("emoji", item.emoji)
                    put("xNorm", item.xNorm.toDouble())
                    put("yNorm", item.yNorm.toDouble())
                    put("scale", item.scale.toDouble())
                }
            )
        }
        return arr.toString()
    }

    fun decodeStickers(json: String): List<StickerItem> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                val emoji = obj.optString("emoji")
                if (emoji.isBlank()) return@mapNotNull null
                StickerItem(
                    id = obj.optString("id", "st_$idx"),
                    emoji = emoji,
                    xNorm = obj.optDouble("xNorm", 0.5).toFloat(),
                    yNorm = obj.optDouble("yNorm", 0.5).toFloat(),
                    scale = obj.optDouble("scale", 1.0).toFloat()
                )
            }
        }.getOrDefault(emptyList())
    }
}
