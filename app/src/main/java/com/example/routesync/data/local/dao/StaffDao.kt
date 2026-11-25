package com.example.routesync.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.routesync.data.local.entity.StaffAccountEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StaffDao {

    @Query("SELECT * FROM staff_accounts WHERE staffId = :staffId AND pin = :pin AND isActive = 1 LIMIT 1")
    fun getStaffAccount(staffId: String, pin: String): Flow<StaffAccountEntity?>

    @Query("SELECT * FROM staff_accounts WHERE staffId = :staffId AND pin = :pin AND isActive = 1 LIMIT 1")
    suspend fun getStaffAccountSync(staffId: String, pin: String): StaffAccountEntity?

    @Query("""
        SELECT sa.* FROM staff_accounts sa
        INNER JOIN buses b ON sa.assignedBusId = b.busId
        WHERE b.busNumber = :busNumber AND sa.pin = :pin AND sa.isActive = 1 AND sa.role = 'DRIVER'
        LIMIT 1
    """)
    fun getDriverByBusNumber(busNumber: String, pin: String): Flow<StaffAccountEntity?>

    @Query("""
        SELECT sa.* FROM staff_accounts sa
        INNER JOIN buses b ON sa.assignedBusId = b.busId
        WHERE b.busNumber = :busNumber AND sa.pin = :pin AND sa.isActive = 1 AND sa.role = 'DRIVER'
        LIMIT 1
    """)
    suspend fun getDriverByBusNumberSync(busNumber: String, pin: String): StaffAccountEntity?

    @Query("SELECT * FROM staff_accounts WHERE isActive = 1")
    fun getAllStaffAccounts(): Flow<List<StaffAccountEntity>>

    @Query("SELECT * FROM staff_accounts ORDER BY role ASC, displayName ASC")
    suspend fun getAllStaffAccountsSync(): List<StaffAccountEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStaffAccount(account: StaffAccountEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStaffAccounts(accounts: List<StaffAccountEntity>)

    @Query("DELETE FROM staff_accounts WHERE staffId = :staffId")
    suspend fun deleteStaffAccountById(staffId: String)
}
