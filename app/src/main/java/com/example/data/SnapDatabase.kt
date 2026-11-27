package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [SnapItemEntity::class], version = 1, exportSchema = false)
abstract class SnapDatabase : RoomDatabase() {
    abstract fun snapItemDao(): SnapItemDao

    companion object {
        @Volatile
        private var instance: SnapDatabase? = null

        fun getInstance(context: Context): SnapDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SnapDatabase::class.java,
                    "snap_action.db",
                ).build().also { instance = it }
            }
        }
    }
}
