package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [MessageEntity::class, BoundaryStateEntity::class],
    version = 1,
    exportSchema = false
)
abstract class NarcistosDatabase : RoomDatabase() {
    abstract fun sparringDao(): SparringDao

    companion object {
        @Volatile
        private var INSTANCE: NarcistosDatabase? = null

        fun getInstance(context: Context): NarcistosDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NarcistosDatabase::class.java,
                    "narcistos.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
