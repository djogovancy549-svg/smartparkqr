package com.example.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface SmartParkDao {

    @Query("SELECT * FROM parking_members ORDER BY waktuDaftarMillis DESC")
    fun observeAllMembers(): Flow<List<ParkingMemberEntity>>

    @Query("SELECT * FROM parking_members WHERE sectionNumber = :sectionNumber AND statusApi != 'NONAKTIF_ARSIP' ORDER BY waktuDaftarMillis DESC")
    fun observeMembersBySection(sectionNumber: Int): Flow<List<ParkingMemberEntity>>

    @Query("SELECT * FROM parking_members WHERE id = :id LIMIT 1")
    suspend fun getMemberById(id: String): ParkingMemberEntity?

    @Query("SELECT * FROM parking_members WHERE UPPER(REPLACE(platNomor, ' ', '')) = UPPER(REPLACE(:platNomor, ' ', '')) AND statusApi = 'AKTIF'")
    suspend fun getActiveByPlate(platNomor: String): List<ParkingMemberEntity>

    @Query("SELECT * FROM parking_members WHERE UPPER(REPLACE(platNomor, ' ', '')) = UPPER(REPLACE(:platNomor, ' ', '')) AND statusApi = 'NONAKTIF_ARSIP' LIMIT 1")
    suspend fun getArchivedByPlate(platNomor: String): ParkingMemberEntity?

    @Query("SELECT * FROM parking_members")
    suspend fun getAllMembersOnce(): List<ParkingMemberEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMember(member: ParkingMemberEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMembers(members: List<ParkingMemberEntity>)

    @Query("SELECT COUNT(*) FROM parking_members")
    suspend fun countMembers(): Int

    @Query("SELECT * FROM gate_tap_logs ORDER BY timestampMillis DESC LIMIT 100")
    fun observeTapLogs(): Flow<List<GateTapLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTapLog(log: GateTapLogEntity)

    @Query("DELETE FROM gate_tap_logs")
    suspend fun clearTapLogs()
}

@Database(
    entities = [ParkingMemberEntity::class, GateTapLogEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class SmartParkDatabase : RoomDatabase() {
    abstract fun smartParkDao(): SmartParkDao
}
