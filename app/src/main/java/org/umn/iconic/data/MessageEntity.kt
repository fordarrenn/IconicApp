package org.umn.iconic.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey
    val id: String,
    val chatRoomId: String,
    val senderId: String,
    val content: String,
    val createdAt: String
)

fun Message.toEntity(): MessageEntity {
    return MessageEntity(
        id = id ?: UUID.randomUUID().toString(),
        chatRoomId = chatRoomId,
        senderId = senderId,
        content = content,
        createdAt = createdAt ?: ""
    )
}

fun MessageEntity.toMessage(): Message {
    return Message(
        id = id,
        chatRoomId = chatRoomId,
        senderId = senderId,
        content = content,
        createdAt = createdAt.ifEmpty { null }
    )
}