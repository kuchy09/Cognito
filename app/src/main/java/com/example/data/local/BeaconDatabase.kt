package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CourseProgressEntity::class,
        AssessmentAttemptEntity::class,
        CommunityPostEntity::class,
        ConvertedBookEntity::class,
        TutorMessageEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class BeaconDatabase : RoomDatabase() {
    abstract fun beaconDao(): BeaconDao

    companion object {
        @Volatile
        private var INSTANCE: BeaconDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE tutor_messages ADD COLUMN sessionId TEXT NOT NULL DEFAULT 'session_initial'"
                )
            }
        }

        fun getInstance(context: Context): BeaconDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BeaconDatabase::class.java,
                    "beacon_learn.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
