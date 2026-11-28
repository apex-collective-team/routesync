package com.example.routesync.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transitDao(): TransitDao
    abstract fun userPrefsDao(): UserPrefsDao
    abstract fun staffDao(): StaffDao

    companion object {
        private const val DATABASE_NAME = "routesync_local.db"

        private fun updateNh169StopCoordinates(db: SupportSQLiteDatabase) {
            db.execSQL(
                "UPDATE stops SET name = 'Vamanjoor Junction', latitude = 12.9175, longitude = 74.9010 WHERE stopId = 'stop_vamanjoor'"
            )
            db.execSQL(
                "UPDATE stops SET name = 'SJEC Gate', latitude = 12.9112, longitude = 74.8973 WHERE stopId = 'stop_sjec'"
            )
        }

        /**
         * Corrects NH169 road-centerline coordinates and names for stop_vamanjoor and stop_sjec
         * in place via SQL UPDATE without triggering ON DELETE CASCADE.
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                updateNh169StopCoordinates(db)
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                updateNh169StopCoordinates(db)
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                updateNh169StopCoordinates(db)
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
