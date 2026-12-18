package com.example.data.cloud

import androidx.annotation.Keep
import com.example.model.AmbientTrack
import com.example.model.CoverStyle
import com.example.model.Diary
import com.example.model.DiaryEntry
import com.example.model.EntryFontStyle
import com.example.model.EntryJsonCodec
import com.example.model.PaperStyle
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudDiary(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val coverStyle: String = CoverStyle.CLASSIC_MAHOGANY.name,
    val paperStyle: String = PaperStyle.CREAM_RULED.name,
    val hasPinLock: Boolean = false,
    val pinHash: String = "",
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): Diary {
        val createdMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis()
        val updatedMillis = updatedAt?.toDate()?.time ?: createdMillis
        return Diary(
            id = id,
            title = title,
            subtitle = subtitle,
            coverStyle = CoverStyle.fromRaw(coverStyle),
            paperStyle = PaperStyle.fromRaw(paperStyle),
            hasPinLock = hasPinLock,
            pinHash = pinHash,
            sortOrder = sortOrder.toInt(),
            createdAtMillis = createdMillis,
            updatedAtMillis = updatedMillis
        )
    }
}

@Keep
@IgnoreExtraProperties
data class CloudEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val diaryId: String = "",
    val dateKey: String = "",
    val title: String = "",
    val bodyText: String = "",
    val moodEmoji: String = "",
    val moodLabel: String = "",
    val fontStyle: String = EntryFontStyle.SERIF.name,
    val fontSizeSp: Long = 17L,
    val bookmarked: Boolean = false,
    val capsuleLocked: Boolean = false,
    val capsuleUnlockDate: String? = null,
    val doodleJson: String? = null,
    val stickersJson: String? = null,
    val ambientTrack: String? = null,
    val aiSummary: String? = null,
    val photoCount: Long = 0L,
    val voiceNoteCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): DiaryEntry {
        val createdMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis()
        val updatedMillis = updatedAt?.toDate()?.time ?: createdMillis
        return DiaryEntry(
            id = id,
            diaryId = diaryId,
            dateKey = dateKey,
            title = title,
            bodyText = bodyText,
            moodEmoji = moodEmoji,
            moodLabel = moodLabel,
            fontStyle = EntryFontStyle.fromRaw(fontStyle),
            fontSizeSp = fontSizeSp.toInt().coerceIn(12, 32),
            bookmarked = bookmarked,
            capsuleLocked = capsuleLocked,
            capsuleUnlockDate = capsuleUnlockDate,
            photoPaths = emptyList(),
            voiceNotes = emptyList(),
            doodleStrokes = EntryJsonCodec.decodeDoodleStrokes(doodleJson.orEmpty()),
            stickers = EntryJsonCodec.decodeStickers(stickersJson.orEmpty()),
            ambientTrack = AmbientTrack.fromRaw(ambientTrack),
            aiSummary = aiSummary,
            createdAtMillis = createdMillis,
            updatedAtMillis = updatedMillis
        )
    }
}
