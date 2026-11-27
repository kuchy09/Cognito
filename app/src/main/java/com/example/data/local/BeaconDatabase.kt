package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CourseProgressEntity::class,
        AssessmentAttemptEntity::class,
        CommunityPostEntity::class,
        ConvertedBookEntity::class,
        TutorMessageEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BeaconDatabase : RoomDatabase() {
    abstract fun beaconDao(): BeaconDao

    companion object {
        @Volatile
        private var INSTANCE: BeaconDatabase? = null

        fun getInstance(context: Context): BeaconDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BeaconDatabase::class.java,
                    "beacon_learn.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
