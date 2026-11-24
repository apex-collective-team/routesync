package com.example.routesync.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.routesync.data.local.dao.StaffDao
import com.example.routesync.data.local.dao.TransitDao
import com.example.routesync.data.local.dao.UserPrefsDao
import com.example.routesync.data.local.entity.BusEntity
import com.example.routesync.data.local.entity.FavouriteEntity
import com.example.routesync.data.local.entity.ReminderEntity
import com.example.routesync.data.local.entity.RouteEntity
import com.example.routesync.data.local.entity.StaffAccountEntity
import com.example.routesync.data.local.entity.StopEntity
import com.example.routesync.data.local.entity.StopTimeEntity
import com.example.routesync.data.local.entity.TripEntity

@Database(
    entities = [
        RouteEntity::class,
        StopEntity::class,
        BusEntity::class,
        TripEntity::class,
        StopTimeEntity::class,
        FavouriteEntity::class,
        ReminderEntity::class,
        StaffAccountEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transitDao(): TransitDao
    abstract fun userPrefsDao(): UserPrefsDao
    abstract fun staffDao(): StaffDao

    companion object {
        private const val DATABASE_NAME = "routesync_local.db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
