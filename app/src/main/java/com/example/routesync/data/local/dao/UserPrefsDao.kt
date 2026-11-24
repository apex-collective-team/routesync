package com.example.routesync.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.routesync.data.local.entity.FavouriteEntity
import com.example.routesync.data.local.entity.ReminderEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserPrefsDao {

    // --- Favourites ---
    @Query("SELECT * FROM favourites ORDER BY createdAtMs DESC")
    fun getAllFavourites(): Flow<List<FavouriteEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favourites WHERE routeId = :routeId AND direction = :direction LIMIT 1)")
    fun isFavourite(routeId: String, direction: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavourite(favourite: FavouriteEntity): Long

    @Query("DELETE FROM favourites WHERE routeId = :routeId AND direction = :direction")
    suspend fun deleteFavourite(routeId: String, direction: String)

    @Query("DELETE FROM favourites WHERE favId = :favId")
    suspend fun deleteFavouriteById(favId: Long)

    // --- Reminders ---
    @Query("SELECT * FROM reminders ORDER BY scheduledMinutes ASC")
    fun getAllReminders(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE isEnabled = 1 ORDER BY triggerEpochMs ASC")
    fun getActiveReminders(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE isEnabled = 1 ORDER BY triggerEpochMs ASC")
    suspend fun getActiveRemindersSync(): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE tripId = :tripId AND stopId = :stopId LIMIT 1")
    fun getReminderByTripAndStop(tripId: String, stopId: String): Flow<ReminderEntity?>

    @Query("SELECT * FROM reminders WHERE tripId = :tripId AND stopId = :stopId LIMIT 1")
    suspend fun getReminderByTripAndStopSync(tripId: String, stopId: String): ReminderEntity?

    @Query("SELECT * FROM reminders WHERE reminderId = :reminderId LIMIT 1")
    suspend fun getReminderById(reminderId: Long): ReminderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: ReminderEntity): Long

    @Update
    suspend fun updateReminder(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE reminderId = :reminderId")
    suspend fun deleteReminderById(reminderId: Long)

    @Query("DELETE FROM reminders WHERE tripId = :tripId AND stopId = :stopId")
    suspend fun deleteReminderByTripAndStop(tripId: String, stopId: String)

    @Query("DELETE FROM reminders WHERE triggerEpochMs < :nowEpochMs")
    suspend fun clearExpiredReminders(nowEpochMs: Long)
}
