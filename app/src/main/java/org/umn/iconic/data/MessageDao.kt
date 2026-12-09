package org.umn.iconic.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE chatRoomId = :chatRoomId ORDER BY createdAt ASC")
    fun getMessagesForRoom(chatRoomId: String): Flow<List<Message>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveMessage(message: Message)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAllMessages(messages: List<Message>)
}
