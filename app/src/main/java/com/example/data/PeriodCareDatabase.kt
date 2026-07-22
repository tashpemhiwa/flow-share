package com.example.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

// ==========================================
// 1. ENTITIES
// ==========================================

@Entity(tableName = "care_spots")
data class CareSpot(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String,
    val locationDescription: String,
    val latitude: Double,
    val longitude: Double,
    val spotType: String, // "RESTROOM", "COMMUNITY_BOX", "STUDENT_CENTER", "PARTNER_STORE"
    val stockStatus: String, // "HIGH", "MEDIUM", "LOW", "EMPTY"
    val isVerified: Boolean = true,
    val lastUpdated: Long = System.currentTimeMillis()
)

@Entity(tableName = "support_requests")
data class SupportRequest(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val requesterAlias: String, // Anonymous identifier (e.g. "Crimson Sparrow")
    val productType: String, // "Pads (Regular)", "Pads (Super)", "Tampons (Regular)", "Tampons (Super)", "Liners", "Menstrual Cup"
    val quantity: Int,
    val urgency: String, // "URGENT", "NEEDED_TODAY", "PREVENTATIVE"
    val description: String, // "In the basement locker", "Can meet behind public library"
    val approxDistanceMiles: Double,
    val status: String, // "PENDING", "OFFERED", "COMPLETED"
    val offeredByAlias: String? = null,
    val dropOffInstructions: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tracker_logs")
data class TrackerLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val startDateLong: Long,
    val endDateLong: Long?,
    val flowIntensity: String, // "LIGHT", "MEDIUM", "HEAVY", "SPOTTING"
    val symptomsJson: String, // Symptoms selected in CSV or JSON (e.g., "Cramps, Fatigue")
    val notes: String = ""
)

@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val sender: String, // "USER" or "AI"
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

// ==========================================
// 2. DAOS
// ==========================================

@Dao
interface CareSpotDao {
    @Query("SELECT * FROM care_spots ORDER BY lastUpdated DESC")
    fun getAllSpots(): Flow<List<CareSpot>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpot(spot: CareSpot)

    @Update
    suspend fun updateSpot(spot: CareSpot)

    @Query("UPDATE care_spots SET stockStatus = :newStatus, lastUpdated = :timestamp WHERE id = :id")
    suspend fun updateStockStatus(id: Int, newStatus: String, timestamp: Long = System.currentTimeMillis())
}

@Dao
interface SupportRequestDao {
    @Query("SELECT * FROM support_requests ORDER BY createdAt DESC")
    fun getAllRequests(): Flow<List<SupportRequest>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRequest(request: SupportRequest)

    @Update
    suspend fun updateRequest(request: SupportRequest)

    @Query("UPDATE support_requests SET status = :status, offeredByAlias = :offeredBy, dropOffInstructions = :instructions WHERE id = :id")
    suspend fun offerSupport(id: Int, status: String, offeredBy: String, instructions: String)

    @Query("UPDATE support_requests SET status = 'COMPLETED' WHERE id = :id")
    suspend fun completeRequest(id: Int)

    @Query("DELETE FROM support_requests WHERE id = :id")
    suspend fun deleteRequest(id: Int)
}

@Dao
interface TrackerLogDao {
    @Query("SELECT * FROM tracker_logs ORDER BY startDateLong DESC")
    fun getAllLogs(): Flow<List<TrackerLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: TrackerLog)

    @Query("DELETE FROM tracker_logs WHERE id = :id")
    suspend fun deleteLogById(id: Int)
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun getChatHistory(): Flow<List<ChatMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessage)

    @Query("DELETE FROM chat_messages")
    suspend fun clearHistory()
}

// ==========================================
// 3. DATABASE
// ==========================================

@Database(
    entities = [CareSpot::class, SupportRequest::class, TrackerLog::class, ChatMessage::class],
    version = 1,
    exportSchema = false
)
abstract class PeriodCareDatabase : RoomDatabase() {
    abstract fun careSpotDao(): CareSpotDao
    abstract fun supportRequestDao(): SupportRequestDao
    abstract fun trackerLogDao(): TrackerLogDao
    abstract fun chatMessageDao(): ChatMessageDao
}
