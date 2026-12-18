package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.AmbientTrack
import com.example.model.CoverStyle
import com.example.model.Diary
import com.example.model.DiaryEntry
import com.example.model.EntryFontStyle
import com.example.model.EntryJsonCodec
import com.example.model.PaperStyle

@Entity(tableName = "diaries")
data class DiaryEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subtitle: String,
    val coverStyle: String,
    val paperStyle: String,
    val hasPinLock: Boolean,
    val pinHash: String,
    val sortOrder: Int,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): Diary = Diary(
        id = id,
        title = title,
        subtitle = subtitle,
        coverStyle = CoverStyle.fromRaw(coverStyle),
        paperStyle = PaperStyle.fromRaw(paperStyle),
        hasPinLock = hasPinLock,
        pinHash = pinHash,
        sortOrder = sortOrder,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun fromDomain(diary: Diary): DiaryEntity = DiaryEntity(
            id = diary.id,
            title = diary.title,
            subtitle = diary.subtitle,
            coverStyle = diary.coverStyle.name,
            paperStyle = diary.paperStyle.name,
            hasPinLock = diary.hasPinLock,
            pinHash = diary.pinHash,
            sortOrder = diary.sortOrder,
            createdAtMillis = diary.createdAtMillis,
            updatedAtMillis = diary.updatedAtMillis
        )
    }
}

@Entity(
    tableName = "diary_entries",
    foreignKeys = [
        ForeignKey(
            entity = DiaryEntity::class,
            parentColumns = ["id"],
            childColumns = ["diaryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["diaryId", "dateKey"], unique = true),
        Index(value = ["dateKey"])
    ]
)
data class DiaryEntryEntity(
    @PrimaryKey val id: String,
    val diaryId: String,
    val dateKey: String,
    val title: String,
    val bodyText: String,
    val moodEmoji: String,
    val moodLabel: String,
    val fontStyle: String,
    val fontSizeSp: Int,
    val bookmarked: Boolean,
    val capsuleLocked: Boolean,
    val capsuleUnlockDate: String?,
    val photoUrisJson: String,
    val voiceNotesJson: String,
    val doodleJson: String,
    val stickersJson: String,
    val ambientTrack: String?,
    val aiSummary: String?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): DiaryEntry = DiaryEntry(
        id = id,
        diaryId = diaryId,
        dateKey = dateKey,
        title = title,
        bodyText = bodyText,
        moodEmoji = moodEmoji,
        moodLabel = moodLabel,
        fontStyle = EntryFontStyle.fromRaw(fontStyle),
        fontSizeSp = fontSizeSp,
        bookmarked = bookmarked,
        capsuleLocked = capsuleLocked,
        capsuleUnlockDate = capsuleUnlockDate,
        photoPaths = EntryJsonCodec.decodeStringList(photoUrisJson),
        voiceNotes = EntryJsonCodec.decodeVoiceNotes(voiceNotesJson),
        doodleStrokes = EntryJsonCodec.decodeDoodleStrokes(doodleJson),
        stickers = EntryJsonCodec.decodeStickers(stickersJson),
        ambientTrack = AmbientTrack.fromRaw(ambientTrack),
        aiSummary = aiSummary,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )

    companion object {
        fun fromDomain(entry: DiaryEntry): DiaryEntryEntity = DiaryEntryEntity(
            id = entry.id,
            diaryId = entry.diaryId,
            dateKey = entry.dateKey,
            title = entry.title,
            bodyText = entry.bodyText,
            moodEmoji = entry.moodEmoji,
            moodLabel = entry.moodLabel,
            fontStyle = entry.fontStyle.name,
            fontSizeSp = entry.fontSizeSp,
            bookmarked = entry.bookmarked,
            capsuleLocked = entry.capsuleLocked,
            capsuleUnlockDate = entry.capsuleUnlockDate,
            photoUrisJson = EntryJsonCodec.encodeStringList(entry.photoPaths),
            voiceNotesJson = EntryJsonCodec.encodeVoiceNotes(entry.voiceNotes),
            doodleJson = EntryJsonCodec.encodeDoodleStrokes(entry.doodleStrokes),
            stickersJson = EntryJsonCodec.encodeStickers(entry.stickers),
            ambientTrack = entry.ambientTrack.name,
            aiSummary = entry.aiSummary,
            createdAtMillis = entry.createdAtMillis,
            updatedAtMillis = entry.updatedAtMillis
        )
    }
}
