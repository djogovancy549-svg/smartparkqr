package com.example.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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

    @Query("SELECT * FROM parking_members WHERE UPPER(REPLACE(platNomor, ' ', '')) = UPPER(REPLACE(:platNomor, ' ', '')) ORDER BY waktuDaftarMillis DESC")
    suspend fun getMembersByPlateOnce(platNomor: String): List<ParkingMemberEntity>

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

    @Query("SELECT * FROM topup_requests ORDER BY createdAtMillis DESC")
    fun observeTopUpRequests(): Flow<List<TopUpRequestEntity>>

    @Query("SELECT * FROM topup_requests WHERE UPPER(REPLACE(platNomor, ' ', '')) = UPPER(REPLACE(:platNomor, ' ', '')) ORDER BY createdAtMillis DESC")
    suspend fun getTopUpRequestsByPlateOnce(platNomor: String): List<TopUpRequestEntity>

    @Query("SELECT * FROM topup_requests WHERE requestId = :requestId LIMIT 1")
    suspend fun getTopUpRequestById(requestId: String): TopUpRequestEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTopUpRequest(request: TopUpRequestEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTopUpRequests(requests: List<TopUpRequestEntity>)
}

@Database(
    entities = [ParkingMemberEntity::class, GateTapLogEntity::class, TopUpRequestEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class SmartParkDatabase : RoomDatabase() {
    abstract fun smartParkDao(): SmartParkDao

    companion object {
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `topup_requests` (
                        `requestId` TEXT NOT NULL,
                        `platNomor` TEXT NOT NULL,
                        `nama` TEXT NOT NULL,
                        `email` TEXT NOT NULL,
                        `alamat` TEXT NOT NULL,
                        `kategoriApi` TEXT NOT NULL,
                        `nominalTopup` INTEGER NOT NULL,
                        `paymentMethodApi` TEXT NOT NULL,
                        `bankTujuan` TEXT NOT NULL,
                        `buktiTransferUri` TEXT NOT NULL,
                        `catatanUser` TEXT NOT NULL,
                        `statusApi` TEXT NOT NULL,
                        `catatanAdmin` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        `verifiedAtMillis` INTEGER,
                        PRIMARY KEY(`requestId`)
                    )
                    """.trimIndent()
                )
            }
        }
    }
}
