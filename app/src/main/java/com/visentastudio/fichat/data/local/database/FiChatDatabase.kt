package com.visentastudio.fichat.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.visentastudio.fichat.data.local.dao.ContactDao
import com.visentastudio.fichat.data.local.dao.MessageDao
import com.visentastudio.fichat.data.local.dao.MeshDeviceDao
import com.visentastudio.fichat.data.local.dao.UserDao
import com.visentastudio.fichat.data.local.entity.ContactEntity
import com.visentastudio.fichat.data.local.entity.MessageEntity
import com.visentastudio.fichat.data.local.entity.MeshDeviceEntity
import com.visentastudio.fichat.data.local.entity.UserEntity

@Database(
    entities = [
        MessageEntity::class,
        MeshDeviceEntity::class,
        UserEntity::class,
        ContactEntity::class
    ],
    version = 17,
    exportSchema = true
)
abstract class FiChatDatabase : RoomDatabase() {
    abstract fun messageDao(): MessageDao
    abstract fun meshDeviceDao(): MeshDeviceDao
    abstract fun userDao(): UserDao
    abstract fun contactDao(): ContactDao

    companion object {
        @Volatile
        private var INSTANCE: FiChatDatabase? = null

        fun getInstance(context: Context): FiChatDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    FiChatDatabase::class.java,
                    "fichat_database"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
