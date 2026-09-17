package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class NearbyPlace(
    val name: String,
    val category: String,
    val latitude: Double,
    val longitude: Double
)

object OverpassService {

    suspend fun getNearbyPlaces(
        latitude: Double,
        longitude: Double,
        radius: Int = 1500
    ): List<NearbyPlace> = withContext(Dispatchers.IO) {

        try {
            val query = """
                [out:json][timeout:20];
                (
                  nwr(around:$radius,$latitude,$longitude)["amenity"~"police|hospital|fire_station|pharmacy|fuel"];
                  nwr(around:$radius,$latitude,$longitude)["shop"~"mall|supermarket"];
                  nwr(around:$radius,$latitude,$longitude)["highway"="bus_stop"];
                  nwr(around:$radius,$latitude,$longitude)["railway"="station"];
                );
                out center;
            """.trimIndent()

            // Alternative reliable public mirror:
            val url = URL("https://maps.mail.ru/osm/tools/overpass/api/interpreter")

            val connection = url.openConnection() as HttpURLConnection

            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.connectTimeout = 10000
            connection.readTimeout = 25000

            connection.setRequestProperty(
                "Content-Type",
                "application/x-www-form-urlencoded; charset=UTF-8"
            )

            connection.setRequestProperty(
                "User-Agent",
                "SATARK Android App"
            )

            val body = "data=" + URLEncoder.encode(query, "UTF-8")

            connection.outputStream.use { output ->
                output.write(body.toByteArray(Charsets.UTF_8))
            }

            val responseCode = connection.responseCode

            val response = if (responseCode in 200..299) {
                connection.inputStream
                    .bufferedReader()
                    .use { it.readText() }
            } else {
                connection.errorStream
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    ?: ""
            }

            connection.disconnect()

            // Server error → don't crash the app
            if (responseCode !in 200..299) {
                println("OVERPASS ERROR: HTTP $responseCode")
                println("OVERPASS RESPONSE: $response")
                return@withContext emptyList()
            }

            // Make sure we actually received JSON
            if (!response.trimStart().startsWith("{")) {
                return@withContext emptyList()
            }

            val json = JSONObject(response)
            val elements = json.optJSONArray("elements")
                ?: return@withContext emptyList()

            val places = mutableListOf<NearbyPlace>()

            for (i in 0 until elements.length()) {

                val element = elements.getJSONObject(i)
                val tags = element.optJSONObject("tags") ?: continue

                val name = tags.optString(
                    "name",
                    "Nearby Place"
                )

                val category = when {
                    tags.optString("amenity") == "police" -> "POLICE"
                    tags.optString("amenity") == "hospital" -> "HOSPITAL"
                    tags.optString("amenity") == "fire_station" -> "FIRE"
                    tags.optString("amenity") == "pharmacy" -> "PHARMACY"
                    tags.optString("amenity") == "fuel" -> "FUEL"
                    tags.optString("shop") == "mall" -> "MALL"
                    tags.optString("shop") == "supermarket" -> "SUPERMARKET"
                    tags.optString("highway") == "bus_stop" -> "BUS_STOP"
                    tags.optString("railway") == "station" -> "STATION"
                    else -> "PUBLIC"
                }

                val lat: Double
                val lon: Double

                if (element.has("lat") && element.has("lon")) {
                    lat = element.getDouble("lat")
                    lon = element.getDouble("lon")
                } else {
                    val center = element.optJSONObject("center")
                        ?: continue

                    lat = center.getDouble("lat")
                    lon = center.getDouble("lon")
                }

                places.add(
                    NearbyPlace(
                        name = name,
                        category = category,
                        latitude = lat,
                        longitude = lon
                    )
                )
            }

            places

        } catch (e: Exception) {
            println("OVERPASS EXCEPTION: ${e.message}")
            emptyList()
        }
    }
}