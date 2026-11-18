package com.kghc4232.anbu.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ActivityEvent::class, SlotSummary::class, GapLog::class, MonitoringGap::class,
        AlertLog::class, PersonalThreshold::class, AlertRecipient::class],
    version = 2,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun activityDao(): ActivityDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "anbu.db")
                // TODO(#13, D-15): 첫 베타 전 제거. 베타 이후 정식 Migration으로 교체한다.
                .fallbackToDestructiveMigration()
                .build()
                .also { instance = it }
        }
    }
}
