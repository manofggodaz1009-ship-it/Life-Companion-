package com.example.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserSyncAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val syncEnabled: Boolean = true,
    val keySaltBase64: String = "",
    val keyVerifierCipherBase64: String = "",
    val keyVerifierIvBase64: String = "",
    val lastSyncSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EncryptedSyncRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val recordType: String = "NOTE",
    val ivBase64: String = "",
    val ciphertextBase64: String = "",
    val checksumSha256: String = "",
    val clientUpdatedAtMillis: Long = 0L,
    val deletedFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class SyncRecordType(val wireName: String) {
    PROFILE("PROFILE"),
    CONTACT("CONTACT"),
    NOTE("NOTE"),
    TASK("TASK"),
    REMINDER("REMINDER"),
    FINANCE("FINANCE"),
    BUDGET("BUDGET"),
    FILE_META("FILE_META"),
    VAULT_META("VAULT_META"),
    CALC_HISTORY("CALC_HISTORY");

    companion object {
        fun safeFrom(raw: String): SyncRecordType =
            entries.firstOrNull { it.wireName == raw } ?: NOTE
    }
}
