package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sos_events")
data class SosEvent(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val activationMethod: String, // "In-App Button", "Shake Trigger", "Volume Up Button", "Quick Dispatch"
    val latitude: Double,
    val longitude: Double,
    val mapsUrl: String,
    val deliveryStatus: String, // "Broadcast Prepared", "Sent via SMS Composer", "Helpline Dialed"
    val contactsNotifiedCount: Int,
    val wasCancelled: Boolean = false,
    val notes: String = ""
)
