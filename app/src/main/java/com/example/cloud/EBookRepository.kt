package com.example.cloud

import android.content.Context
import android.util.Base64
import androidx.annotation.Keep
import com.example.R
import com.example.data.EBookEntity
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.io.File

@Keep
@IgnoreExtraProperties
data class EBookCloudItem(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    val title: String = "",
    val author: String = "",
    val category: String = "",
    val description: String = "",
    val visibility: String = "PRIVATE", // PUBLIC or PRIVATE
    val mimeType: String = "text/plain",
    val fileSizeBytes: Long = 0L,
    val contentBase64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun decodeBytes(): ByteArray {
        return try {
            if (contentBase64.isBlank()) ByteArray(0)
            else Base64.decode(contentBase64, Base64.DEFAULT)
        } catch (_: Exception) {
            ByteArray(0)
        }
    }
}

class EBookRepository(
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
            ?: throw IllegalStateException("Please sign in with Google or Phone OTP to access cloud e-books.")
    }

    private fun sanitizeId(raw: String): String {
        return raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "ebook" }.take(120)
    }

    fun observePublicEBooks(): Flow<List<EBookCloudItem>> = flow {
        val uid = requireUserId()
        val query = db.collection("ebooks").whereEqualTo("visibility", "PUBLIC")
        query.snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(EBookCloudItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val ex = firestoreError ?: (error as? Exception)
                if (ex != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(ex, OperationType.LIST, "ebooks/public")
                }
                throw error
            }
            .collect { emit(it) }
    }

    fun observeMyCloudEBooks(ownerUid: String): Flow<List<EBookCloudItem>> = flow {
        val uid = requireUserId()
        check(uid == ownerUid) { "Signed-in user changed." }
        val query = db.collection("ebooks").whereEqualTo("ownerUid", uid)
        query.snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(EBookCloudItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val ex = firestoreError ?: (error as? Exception)
                if (ex != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(ex, OperationType.LIST, "ebooks/owner_$uid")
                }
                throw error
            }
            .collect { emit(it) }
    }

    suspend fun publishOrSaveCloudEBook(
        ebook: EBookEntity,
        ownerDisplayName: String
    ): Result<String> {
        val safeId = sanitizeId(ebook.id)
        val path = "ebooks/$safeId"
        return try {
            val uid = requireUserId()
            val rawBytes: ByteArray = when {
                ebook.localFilePath.isNotBlank() && File(ebook.localFilePath).exists() -> {
                    File(ebook.localFilePath).readBytes()
                }
                ebook.textContent.isNotBlank() -> {
                    ebook.textContent.toByteArray(Charsets.UTF_8)
                }
                else -> ByteArray(0)
            }

            // Firestore document cap safety (~520 KB raw -> ~700k Base64 chars, below 720,000 rules limit)
            val base64Content = if (rawBytes.isNotEmpty() && rawBytes.size <= 520_000) {
                Base64.encodeToString(rawBytes, Base64.NO_WRAP)
            } else if (rawBytes.size > 520_000) {
                val truncatedNotice = "${ebook.title}\nBy ${ebook.author}\n\n[Full file (${rawBytes.size / 1024} KB) stored locally on owner device. Description: ${ebook.description}]"
                Base64.encodeToString(truncatedNotice.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            } else {
                ""
            }
            require(base64Content.length <= 720_000) { "E-Book payload exceeds Firestore 720 KB text/base64 limit." }

            val safeMime = when (ebook.mimeType) {
                "application/pdf", "text/plain", "application/epub+zip" -> ebook.mimeType
                else -> "text/plain"
            }
            val effectiveMime = if (rawBytes.size > 520_000) "text/plain" else safeMime
            val safeVisibility = if (ebook.visibility == "PUBLIC") "PUBLIC" else "PRIVATE"

            val docRef = db.collection("ebooks").document(safeId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updateData = mapOf(
                    "title" to ebook.title.ifBlank { "Untitled E-Book" }.take(140),
                    "author" to ebook.author.ifBlank { "Antony Daniel" }.take(120),
                    "category" to ebook.category.ifBlank { "Spiritual" }.take(40),
                    "description" to ebook.description.take(500),
                    "visibility" to safeVisibility,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updateData).await()
            } else {
                val createData = mapOf(
                    "ownerUid" to uid,
                    "ownerName" to ownerDisplayName.ifBlank { "Antony Daniel" }.take(120),
                    "title" to ebook.title.ifBlank { "Untitled E-Book" }.take(140),
                    "author" to ebook.author.ifBlank { "Antony Daniel" }.take(120),
                    "category" to ebook.category.ifBlank { "Spiritual" }.take(40),
                    "description" to ebook.description.take(500),
                    "visibility" to safeVisibility,
                    "mimeType" to effectiveMime,
                    "fileSizeBytes" to ebook.fileSizeBytes.coerceAtLeast(0L),
                    "contentBase64" to base64Content,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createData).await()
            }
            Result.success(safeId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateVisibility(ebookId: String, newVisibility: String): Result<Unit> {
        val safeId = sanitizeId(ebookId)
        val path = "ebooks/$safeId"
        return try {
            requireUserId()
            val safeVis = if (newVisibility == "PUBLIC") "PUBLIC" else "PRIVATE"
            db.collection("ebooks").document(safeId).update(
                mapOf(
                    "visibility" to safeVis,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudEBook(ebookId: String): Result<Unit> {
        val safeId = sanitizeId(ebookId)
        val path = "ebooks/$safeId"
        return try {
            requireUserId()
            db.collection("ebooks").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
