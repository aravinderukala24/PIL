package com.example.data.cloud

import android.content.Context
import android.util.Base64
import com.example.R
import com.example.model.Diary
import com.example.model.DiaryEntry
import com.example.model.EntryJsonCodec
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

data class CloudBackupSummary(
    val diariesCount: Int,
    val entriesCount: Int
)

class CloudBackupRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before using cloud backup.")
    }

    suspend fun backupAll(
        diaries: List<Diary>,
        entries: List<DiaryEntry>,
        passphrase: String? = null
    ): Result<CloudBackupSummary> {
        var currentPath = "users"
        return try {
            val uid = requireUserId()
            val diariesCol = db.collection("users").document(uid).collection("diaries")
            val entriesCol = db.collection("users").document(uid).collection("entries")

            val existingDiaryIds = diariesCol.get().await().documents.map { it.id }.toSet()
            val existingEntryIds = entriesCol.get().await().documents.map { it.id }.toSet()

            // Write diaries first so entry security rule exists(...) check always succeeds
            for (diary in diaries) {
                val safeId = sanitizeDocId(diary.id)
                val docRef = diariesCol.document(safeId)
                currentPath = docRef.path
                val exists = existingDiaryIds.contains(safeId)
                if (exists) {
                    val updatePayload = mapOf(
                        "title" to diary.title.take(80).ifBlank { "Untitled Diary" },
                        "subtitle" to diary.subtitle.take(140),
                        "coverStyle" to diary.coverStyle.name,
                        "paperStyle" to diary.paperStyle.name,
                        "hasPinLock" to diary.hasPinLock,
                        "pinHash" to diary.pinHash.take(128),
                        "sortOrder" to diary.sortOrder.coerceIn(0, 10000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.update(updatePayload).await()
                } else {
                    val createPayload = mapOf(
                        "userId" to uid,
                        "title" to diary.title.take(80).ifBlank { "Untitled Diary" },
                        "subtitle" to diary.subtitle.take(140),
                        "coverStyle" to diary.coverStyle.name,
                        "paperStyle" to diary.paperStyle.name,
                        "hasPinLock" to diary.hasPinLock,
                        "pinHash" to diary.pinHash.take(128),
                        "sortOrder" to diary.sortOrder.coerceIn(0, 10000),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.set(createPayload).await()
                }
            }

            val meaningfulEntries = entries.filter { it.hasMeaningfulContent }
            for (entry in meaningfulEntries) {
                val safeEntryId = sanitizeDocId(entry.id)
                val safeDiaryId = sanitizeDocId(entry.diaryId)
                val docRef = entriesCol.document(safeEntryId)
                currentPath = docRef.path

                val encodedTitle = maybeEncrypt(entry.title, passphrase).take(200)
                val encodedBody = maybeEncrypt(entry.bodyText, passphrase).take(50000)
                val doodleStr = EntryJsonCodec.encodeDoodleStrokes(entry.doodleStrokes)
                    .takeIf { entry.doodleStrokes.isNotEmpty() && it.length <= 100000 }
                val stickersStr = EntryJsonCodec.encodeStickers(entry.stickers)
                    .takeIf { entry.stickers.isNotEmpty() && it.length <= 20000 }
                val unlockDate = entry.capsuleUnlockDate?.takeIf { it.length <= 10 }
                val ambient = entry.ambientTrack.name.takeIf { it.length <= 40 }
                val summary = entry.aiSummary?.takeIf { it.isNotBlank() }?.take(4000)

                if (existingEntryIds.contains(safeEntryId)) {
                    val updatePayload = mutableMapOf<String, Any?>(
                        "title" to encodedTitle,
                        "bodyText" to encodedBody,
                        "moodEmoji" to entry.moodEmoji.take(16),
                        "moodLabel" to entry.moodLabel.take(40),
                        "fontStyle" to entry.fontStyle.name,
                        "fontSizeSp" to entry.fontSizeSp.coerceIn(12, 32),
                        "bookmarked" to entry.bookmarked,
                        "capsuleLocked" to entry.capsuleLocked,
                        "capsuleUnlockDate" to unlockDate,
                        "doodleJson" to doodleStr,
                        "stickersJson" to stickersStr,
                        "ambientTrack" to ambient,
                        "aiSummary" to summary,
                        "photoCount" to entry.photoPaths.size.coerceIn(0, 50),
                        "voiceNoteCount" to entry.voiceNotes.size.coerceIn(0, 20),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null } as Map<String, Any>
                    docRef.update(updatePayload).await()
                } else {
                    val createPayload = mutableMapOf<String, Any?>(
                        "userId" to uid,
                        "diaryId" to safeDiaryId,
                        "dateKey" to entry.dateKey.take(10),
                        "title" to encodedTitle,
                        "bodyText" to encodedBody,
                        "moodEmoji" to entry.moodEmoji.take(16),
                        "moodLabel" to entry.moodLabel.take(40),
                        "fontStyle" to entry.fontStyle.name,
                        "fontSizeSp" to entry.fontSizeSp.coerceIn(12, 32),
                        "bookmarked" to entry.bookmarked,
                        "capsuleLocked" to entry.capsuleLocked,
                        "capsuleUnlockDate" to unlockDate,
                        "doodleJson" to doodleStr,
                        "stickersJson" to stickersStr,
                        "ambientTrack" to ambient,
                        "aiSummary" to summary,
                        "photoCount" to entry.photoPaths.size.coerceIn(0, 50),
                        "voiceNoteCount" to entry.voiceNotes.size.coerceIn(0, 20),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null } as Map<String, Any>
                    docRef.set(createPayload).await()
                }
            }

            Result.success(CloudBackupSummary(diaries.size, meaningfulEntries.size))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun restoreAll(passphrase: String? = null): Result<Pair<List<Diary>, List<DiaryEntry>>> {
        var currentPath = "users"
        return try {
            val uid = requireUserId()
            currentPath = "users/$uid/diaries"
            val diarySnap = db.collection("users").document(uid).collection("diaries").get().await()
            val diaries = diarySnap.toObjects(
                CloudDiary::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).map { it.toDomain() }

            currentPath = "users/$uid/entries"
            val entrySnap = db.collection("users").document(uid).collection("entries").get().await()
            val entries = entrySnap.toObjects(
                CloudEntry::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).map { cloud ->
                val domain = cloud.toDomain()
                domain.copy(
                    title = maybeDecrypt(domain.title, passphrase),
                    bodyText = maybeDecrypt(domain.bodyText, passphrase)
                )
            }

            Result.success(diaries to entries)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, currentPath)
            Result.failure(e)
        }
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.ifBlank { "doc_${System.currentTimeMillis()}" }.take(128)
    }

    private fun maybeEncrypt(plain: String, passphrase: String?): String {
        if (passphrase.isNullOrBlank() || plain.isBlank()) return plain
        val keyBytes = MessageDigest.getInstance("SHA-256")
            .digest(passphrase.toByteArray(Charsets.UTF_8))
        val iv = ByteArray(12).apply { SecureRandom().nextBytes(this) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        val combined = iv + encrypted
        return ENC_PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun maybeDecrypt(value: String, passphrase: String?): String {
        if (!value.startsWith(ENC_PREFIX) || passphrase.isNullOrBlank()) return value
        return runCatching {
            val raw = Base64.decode(value.removePrefix(ENC_PREFIX), Base64.NO_WRAP)
            if (raw.size <= 12) return value
            val iv = raw.copyOfRange(0, 12)
            val cipherText = raw.copyOfRange(12, raw.size)
            val keyBytes = MessageDigest.getInstance("SHA-256")
                .digest(passphrase.toByteArray(Charsets.UTF_8))
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(128, iv))
            String(cipher.doFinal(cipherText), Charsets.UTF_8)
        }.getOrDefault(value)
    }

    private companion object {
        const val ENC_PREFIX = "ENC_V1:"
    }
}
