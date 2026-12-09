package org.umn.iconic.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "app_notifications")
data class AppNotification(
    @PrimaryKey val id: String,
    @SerialName("recipient_id") val recipientId: String,
    @SerialName("sender_id") val senderId: String? = null,
    val type: String,
    @SerialName("reference_id") val referenceId: String? = null,
    val title: String,
    val body: String,
    @SerialName("is_read") val isRead: Boolean = false,
    @SerialName("is_deleted") val isDeleted: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null
)
