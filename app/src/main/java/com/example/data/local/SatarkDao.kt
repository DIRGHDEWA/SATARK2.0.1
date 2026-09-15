package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.DangerReport
import com.example.data.model.EmergencyContact
import com.example.data.model.SafePlace
import com.example.data.model.SosEvent
import kotlinx.coroutines.flow.Flow

@Dao
interface SatarkDao {

    // Danger Reports
    @Query("SELECT * FROM danger_reports ORDER BY timestamp DESC")
    fun getAllReports(): Flow<List<DangerReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: DangerReport): Long

    @Query("UPDATE danger_reports SET upvotes = upvotes + 1 WHERE id = :id")
    suspend fun upvoteReport(id: Int)

    @Query("DELETE FROM danger_reports WHERE id = :id")
    suspend fun deleteReport(id: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllReports(reports: List<DangerReport>)

    // Safe Places
    @Query("SELECT * FROM safe_places ORDER BY distanceMeters ASC")
    fun getAllSafePlaces(): Flow<List<SafePlace>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSafePlace(place: SafePlace): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllSafePlaces(places: List<SafePlace>)

    // Emergency Contacts
    @Query("SELECT * FROM emergency_contacts ORDER BY isPrimary DESC, id ASC")
    fun getAllContacts(): Flow<List<EmergencyContact>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: EmergencyContact): Long

    @Update
    suspend fun updateContact(contact: EmergencyContact)

    @Delete
    suspend fun deleteContact(contact: EmergencyContact)

    @Query("UPDATE emergency_contacts SET isPrimary = 0")
    suspend fun clearPrimaryContacts()

    @Query("UPDATE emergency_contacts SET isPrimary = 1 WHERE id = :contactId")
    suspend fun setPrimaryContact(contactId: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllContacts(contacts: List<EmergencyContact>)

    // SOS Event History
    @Query("SELECT * FROM sos_events ORDER BY timestamp DESC")
    fun getAllSosEvents(): Flow<List<SosEvent>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSosEvent(event: SosEvent): Long

    @Query("DELETE FROM sos_events")
    suspend fun clearAllSosEvents()
}
