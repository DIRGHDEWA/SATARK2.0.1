package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object BackendService {

    // REPLACE with your PC's Wi-Fi IPv4 address from ipconfig
    private const val BASE_URL = "http://192.168.1.33:5000"

    suspend fun registerUser(
        name: String,
        phone: String,
        emergencyContacts: List<Pair<String, String>> = emptyList()
    ): String? = withContext(Dispatchers.IO) {
        try {
            val url = URL("$BASE_URL/api/users/register")
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                doOutput = true
                doInput = true
                connectTimeout = 5000
                readTimeout = 5000
            }

            val contactsArray = JSONArray()
            emergencyContacts.forEach { (cName, cPhone) ->
                contactsArray.put(JSONObject().apply {
                    put("name", cName)
                    put("phone", cPhone)
                    put("relation", "Family")
                })
            }

            val jsonBody = JSONObject().apply {
                put("name", name)
                put("phone", phone)
                put("emergencyContacts", contactsArray)
            }

            val jsonString = jsonBody.toString()
            android.util.Log.e("SATARK_DEBUG", "Actual JSON Payload sent: $jsonString")

            // Write raw UTF-8 bytes directly and flush
            connection.outputStream.use { os ->
                val input = jsonString.toByteArray(Charsets.UTF_8)
                os.write(input, 0, input.size)
                os.flush()
            }

            val responseCode = connection.responseCode
            android.util.Log.e("SATARK_DEBUG", "HTTP Response Code: $responseCode")

            if (responseCode in 200..299) {
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                android.util.Log.e("SATARK_DEBUG", "Server Response: $response")
                val jsonObj = JSONObject(response)
                val user = jsonObj.getJSONObject("user")
                return@withContext user.getString("_id")
            } else {
                val errorStream = connection.errorStream?.bufferedReader()?.use { it.readText() }
                android.util.Log.e("SATARK_DEBUG", "Server Error Body: $errorStream")
            }
        } catch (e: Exception) {
            android.util.Log.e("SATARK_DEBUG", "Connection Exception: ${e.javaClass.simpleName} - ${e.message}")
        }
        null
    }
    suspend fun triggerSos(
        userId: String,
        latitude: Double,
        longitude: Double,
        batteryLevel: Int? = null
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val url = URL("$BASE_URL/api/sos/trigger")
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                doOutput = true
                doInput = true
                connectTimeout = 5000
                readTimeout = 5000
            }

            val jsonBody = JSONObject().apply {
                put("userId", userId)
                put("latitude", latitude)
                put("longitude", longitude)
                if (batteryLevel != null) put("batteryLevel", batteryLevel)
            }

            val jsonString = jsonBody.toString()
            android.util.Log.e("SATARK_DEBUG", "SOS Payload: $jsonString")

            connection.outputStream.use { os ->
                val input = jsonString.toByteArray(Charsets.UTF_8)
                os.write(input, 0, input.size)
                os.flush()
            }

            val responseCode = connection.responseCode
            android.util.Log.e("SATARK_DEBUG", "SOS Response Code: $responseCode")
            return@withContext responseCode in 200..299
        } catch (e: Exception) {
            android.util.Log.e("SATARK_DEBUG", "SOS Exception: ${e.message}")
            return@withContext false
        }
    }
}