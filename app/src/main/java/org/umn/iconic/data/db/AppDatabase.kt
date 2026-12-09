package org.umn.iconic.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import org.umn.iconic.data.AppNotification
import org.umn.iconic.data.AppNotificationDao
import org.umn.iconic.data.Message
import org.umn.iconic.data.MessageDao
import org.umn.iconic.data.UserProfile
import org.umn.iconic.data.UserProfileDao

@Database(
    entities = [UserProfile::class, Message::class, AppNotification::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun messageDao(): MessageDao
    abstract fun notificationDao(): AppNotificationDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "iconic_database"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
