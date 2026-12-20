package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TrackEntity::class,
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class,
        ListeningHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SevenMuseDatabase : RoomDatabase() {
    abstract fun dao(): SevenMuseDao

    companion object {
        @Volatile
        private var instance: SevenMuseDatabase? = null

        fun getInstance(context: Context): SevenMuseDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SevenMuseDatabase::class.java,
                    "sevenmuse_local.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
