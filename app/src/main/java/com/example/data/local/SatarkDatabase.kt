package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.DangerReport
import com.example.data.model.EmergencyContact
import com.example.data.model.SafePlace
import com.example.data.model.SosEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [DangerReport::class, SafePlace::class, EmergencyContact::class, SosEvent::class],
    version = 2,
    exportSchema = false
)
abstract class SatarkDatabase : RoomDatabase() {

    abstract fun satarkDao(): SatarkDao

    companion object {
        @Volatile
        private var INSTANCE: SatarkDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): SatarkDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SatarkDatabase::class.java,
                    "satark_safety_database"
                )
                .addCallback(SatarkDatabaseCallback(scope))
                .fallbackToDestructiveMigration(true)
                .build()
                INSTANCE = instance
                instance
            }
        }

        private class SatarkDatabaseCallback(
            private val scope: CoroutineScope
        ) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    scope.launch(Dispatchers.IO) {
                        populateSeedData(database.satarkDao())
                    }
                }
            }

            suspend fun populateSeedData(dao: SatarkDao) {
                val demoSafePlaces = listOf(
                    SafePlace(
                        name = "Central Metro Police Station",
                        category = "POLICE",
                        address = "Sector 4 Metro Station Ground Floor, East Gate",
                        phone = "112",
                        latitude = 28.6139,
                        longitude = 77.2090,
                        distanceMeters = 350,
                        isOpen24Hours = true,
                        verificationStatus = "Govt Official Police Booth",
                        isDemoData = true
                    ),
                    SafePlace(
                        name = "City Civil Hospital & 24/7 Trauma Care",
                        category = "HOSPITAL",
                        address = "Ring Road, Near National Park Crossing",
                        phone = "108",
                        latitude = 28.6180,
                        longitude = 77.2150,
                        distanceMeters = 620,
                        isOpen24Hours = true,
                        verificationStatus = "Verified Govt Hospital",
                        isDemoData = true
                    ),
                    SafePlace(
                        name = "Nirbhaya Women Safety & One-Stop Crisis Centre",
                        category = "HELP_CENTER",
                        address = "Community Complex, Block B, Main Road",
                        phone = "1091",
                        latitude = 28.6110,
                        longitude = 77.2020,
                        distanceMeters = 500,
                        isOpen24Hours = true,
                        verificationStatus = "Official Helpline Kiosk",
                        isDemoData = true
                    ),
                    SafePlace(
                        name = "Delhi Metro CISF Security Control Post",
                        category = "METRO_SECURITY",
                        address = "Station Concourse Area, Gate No. 2",
                        phone = "011-23412345",
                        latitude = 28.6205,
                        longitude = 77.2100,
                        distanceMeters = 780,
                        isOpen24Hours = true,
                        verificationStatus = "CISF Security Outpost",
                        isDemoData = true
                    ),
                    SafePlace(
                        name = "Fire & Emergency Response Station 14",
                        category = "FIRE_STATION",
                        address = "South Radial Avenue, Plot 8",
                        phone = "101",
                        latitude = 28.6080,
                        longitude = 77.2200,
                        distanceMeters = 1100,
                        isOpen24Hours = true,
                        verificationStatus = "Municipal Fire Station",
                        isDemoData = true
                    )
                )
                dao.insertAllSafePlaces(demoSafePlaces)

                val now = System.currentTimeMillis()
                val demoReports = listOf(
                    DangerReport(
                        title = "Non-functional High-Mast Streetlights",
                        category = "Poor Lighting",
                        description = "Entire 300m stretch near college exit is pitch black after 7 PM. Group of unfamiliar bikes idling without plates.",
                        latitude = 28.6160,
                        longitude = 77.2050,
                        address = "College North Gate Link Road",
                        timestamp = now - (35 * 60 * 1000), // 35 min ago
                        reporterId = "Student Council Volunteer",
                        severity = "HIGH",
                        verificationStatus = "Community Verified",
                        confidenceScore = 92,
                        upvotes = 28,
                        aiSummary = "Hazard: Zero illumination with isolated idling vehicles. Recommended action: Use main boulevard bypass.",
                        isDemoData = true
                    ),
                    DangerReport(
                        title = "Harassment & Group Stalking Reported",
                        category = "Harassment / Stalking",
                        description = "Two pedestrians reported aggressive catcalling and following by men standing near abandoned warehouse corner.",
                        latitude = 28.6115,
                        longitude = 77.2130,
                        address = "Old Industrial By-lane crossing",
                        timestamp = now - (2 * 3600 * 1000), // 2 hrs ago
                        reporterId = "Verified Citizen #418",
                        severity = "HIGH",
                        verificationStatus = "Official Confirmed",
                        confidenceScore = 96,
                        upvotes = 45,
                        aiSummary = "High threat level: Hostile harassment reported. Active police PCR van requested for patrol.",
                        isDemoData = true
                    ),
                    DangerReport(
                        title = "Desolate Pedestrian Subway with Broken Lamps",
                        category = "Desolate Area",
                        description = "Subway underpass has zero foot traffic after 8 PM, blind corners, and waterlogging. Camera appears vandalized.",
                        latitude = 28.6190,
                        longitude = 77.2010,
                        address = "Railway Underpass 3",
                        timestamp = now - (5 * 3600 * 1000),
                        reporterId = "Daily Commuter",
                        severity = "MEDIUM",
                        verificationStatus = "Community Verified",
                        confidenceScore = 84,
                        upvotes = 19,
                        aiSummary = "Environmental Vulnerability: Poor surveillance and desolate terrain. Avoid solo transit.",
                        isDemoData = true
                    ),
                    DangerReport(
                        title = "Unattended Construction Trench on Footpath",
                        category = "Road Obstruction",
                        description = "Deep unbarricaded ditch on pedestrian sidewalk with no warning signs. Trip hazard for senior citizens.",
                        latitude = 28.6145,
                        longitude = 77.2180,
                        address = "Market Peripheral Lane",
                        timestamp = now - (8 * 3600 * 1000),
                        reporterId = "Resident Welfare Volunteer",
                        severity = "LOW",
                        verificationStatus = "Under Review",
                        confidenceScore = 78,
                        upvotes = 11,
                        aiSummary = "Infrastructure Hazard: Physical obstacle in walking path. Low threat of violence, high trip risk.",
                        isDemoData = true
                    )
                )
                dao.insertAllReports(demoReports)

                val demoContacts = listOf(
                    EmergencyContact(
                        name = "Mom & Dad (Family Guardian)",
                        phone = "+91 98765 43210",
                        relationship = "Parents",
                        isPrimary = true,
                        notifyOnSos = true
                    ),
                    EmergencyContact(
                        name = "Ayush Kumar (Batchmate / Roommate)",
                        phone = "+91 98111 22334",
                        relationship = "Peer / Close Friend",
                        isPrimary = false,
                        notifyOnSos = true
                    ),
                    EmergencyContact(
                        name = "Dronacharya Campus Safety Helpline",
                        phone = "0124-2329900",
                        relationship = "Institutional Support",
                        isPrimary = false,
                        notifyOnSos = true
                    )
                )
                dao.insertAllContacts(demoContacts)

                dao.insertSosEvent(
                    SosEvent(
                        timestamp = now - 86400000L,
                        activationMethod = "Quick Dispatch (112)",
                        latitude = 28.6139,
                        longitude = 77.2090,
                        mapsUrl = "https://maps.google.com/?q=28.6139,77.2090",
                        deliveryStatus = "Sent via SMS Composer",
                        contactsNotifiedCount = 3,
                        wasCancelled = false,
                        notes = "Drill test completed safely. Emergency contacts verified broadcast."
                    )
                )
            }
        }
    }
}
