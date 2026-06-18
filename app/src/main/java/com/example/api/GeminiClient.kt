package com.example.api

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent"

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun optimizeRoute(
        source: String,
        destination: String,
        cargoWeightTons: Double,
        vehicleModel: String
    ): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.w(TAG, "Gemini API key is not configured, running local optimization prediction.")
            return@withContext getLocalOptimization(source, destination, cargoWeightTons, vehicleModel)
        }

        val prompt = """
            You are an expert heavy-duty lorry driver route consultant in India specializing in fuel efficiency, safety, and secure rest stop planning on National Highways.
            
            Provide a detailed fuel efficiency and security optimization guide for a logistics transit from $source to $destination inside India.
            Vehicle Stats: Heavy $vehicleModel with $cargoWeightTons Tonnes cargo load.
            
            Format your response clearly. Do not use markdown headers besides simple bold keys. Keep it neat and highly readable on driver's mobile dashboards:
            
            KEY ROUTE METRICS:
            • Segment & Highways: Suggest primary national highways (e.g. NH-48, NH-44).
            • Safe Cruising Speed: List target speed (e.g. 50-60 km/h) for best fuel economy on this leg.
            • Estimated Fuel Burn: Estimate average Liters per 100 KM or average km/L expected for the vehicle.
            
            ECO-DRIVING STRATEGY FOR FUEL OUTCOMES:
            1. Gear Management & Slope climbing instructions tailored to segments of this route.
            2. High-congestion points or major toll-plazas where idling must be optimized.
            3. Safety protocols for overnight secure parking.
            
            SECURE HIGHWAY STOPPING PLACES:
            • Primary Safe Spot: Suggest a secure checkpoint, major IndianOil Swagat plaza or parking hub nearby.
            • Secondary Emergency Spot: Emergency backup rest stop.
            
            Make the tone respectful, professional, and practical for Indian truck transport.
        """.trimIndent()

        try {
            val jsonRequest = JSONObject()
            val contentsArray = JSONArray()
            val contentObj = JSONObject()
            val partsArray = JSONArray()
            val partObj = JSONObject()
            
            partObj.put("text", prompt)
            partsArray.put(partObj)
            contentObj.put("parts", partsArray)
            contentsArray.put(contentObj)
            jsonRequest.put("contents", contentsArray)

            val mediaType = "application/json; charset=utf-8".toMediaType()
            val body = jsonRequest.toString().toRequestBody(mediaType)
            
            val request = Request.Builder()
                .url("$BASE_URL?key=$apiKey")
                .post(body)
                .build()

            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                Log.e(TAG, "API call failed: ${response.code} ${response.message}")
                return@withContext getLocalOptimization(source, destination, cargoWeightTons, vehicleModel)
            }

            val responseString = response.body?.string() ?: ""
            val jsonResponse = JSONObject(responseString)
            val candidates = jsonResponse.optJSONArray("candidates")
            if (candidates != null && candidates.length() > 0) {
                val candidateObj = candidates.getJSONObject(0)
                val responseContent = candidateObj.optJSONObject("content")
                if (responseContent != null) {
                    val parts = responseContent.optJSONArray("parts")
                    if (parts != null && parts.length() > 0) {
                        return@withContext parts.getJSONObject(0).optString("text", "No routing details.")
                    }
                }
            }
            return@withContext getLocalOptimization(source, destination, cargoWeightTons, vehicleModel)
        } catch (e: Exception) {
            Log.e(TAG, "Error executing Gemini API route optimization", e)
            return@withContext getLocalOptimization(source, destination, cargoWeightTons, vehicleModel)
        }
    }

    fun getLocalOptimization(
        source: String,
        destination: String,
        cargoWeight: Double,
        vehicle: String
    ): String {
        // High fidelity local routing simulator based on actual Indian highways
        val distance = estimateDistance(source, destination)
        val routeName = getRouteShortName(source, destination)
        
        // typical diesel mileage for 12/14 wheeler laden is 3.2 - 4.5 km/L. 
        // More cargo weight reduces efficiency.
        val baseMileage = when {
            cargoWeight > 25 -> 2.8
            cargoWeight > 15 -> 3.3
            else -> 4.2
        }
        val estimatedLiters = (distance / baseMileage).toInt()
        val dieselRate = 94.50 // avg diesel rate in INR
        val totalCost = (estimatedLiters * dieselRate).toInt()

        return """
            KEY ROUTE METRICS:
            • Highway Corridor: $routeName Corridor
            • Target Economical Speed: 50 - 55 km/h (cruising in top gear)
            • Distance Estimate: $distance km
            • Simulated Fuel Consumption: $estimatedLiters Liters Diesel (~${baseMileage} km/L)
            • Expected Diesel Cost: ₹$totalCost (calculated at ₹$dieselRate/L)
            
            ECO-DRIVING STRATEGY FOR FUEL OUTCOMES:
            1. Constant Speed Cruising: Maintain momentum on smooth segments. Heavy braking at speed breakers ruins fuel economy. Avoid aggressive flooring after toll-plazas.
            2. Slope Strategy: For ghat sections, downshift early rather than stalling in higher gears. Engine deceleration saves brake wear in descending curves.
            3. Smart Idling Rule: Switch off the engine if stopped for more than 2 minutes at border checkpoints or tolls. Truck engines burn up to 1.5 liters of diesel per hour idling.
            
            SECURE HIGHWAY STOPPING PLACES:
            • Recommended Safe Spot: NH-48 Swagat Truck Stop or expressway dhabas with secured fences. Look for parking yards storing more than 50 heavy trucks to ensure guard patrols.
            • Backup Shelter: Large IndianOil Co. COCO station yard. Has CCTV surveillance and water facilities. 
            
            SAFETY NOTE: Never park on dark unlit highway shoulders in ghat sections. Always lock standard lockbolts before resting.
        """.trimIndent()
    }

    private fun getRouteShortName(source: String, destination: String): String {
        return if (source.contains("Mumbai", ignoreCase = true) && destination.contains("Delhi", ignoreCase = true)) {
            "NH-48 Golden Quadrilateral"
        } else if (source.contains("Delhi", ignoreCase = true) && destination.contains("Mumbai", ignoreCase = true)) {
            "NH-48 Golden Quadrilateral"
        } else if (source.contains("Bangalore", ignoreCase = true) && destination.contains("Chennai", ignoreCase = true)) {
            "NH-48 Corridor"
        } else if (source.contains("Delhi", ignoreCase = true) && destination.contains("Kolkata", ignoreCase = true)) {
            "NH-19 Grand Trunk Highway"
        } else if (source.contains("Kashmir", ignoreCase = true) || destination.contains("Kanyakumari", ignoreCase = true) || source.contains("Jhansi", ignoreCase = true)) {
            "NH-44 North-South Highway"
        } else {
            "Indian National Highway (NH)"
        }
    }

    fun estimateDistance(source: String, destination: String): Int {
        val src = source.lowercase()
        val dst = destination.lowercase()
        
        // Approximate Indian Highway Distances
        return when {
            src.contains("mumbai") && dst.contains("delhi") -> 1410
            src.contains("delhi") && dst.contains("mumbai") -> 1410
            src.contains("bangalore") && dst.contains("chennai") -> 350
            src.contains("chennai") && dst.contains("bangalore") -> 350
            src.contains("mumbai") && dst.contains("bangalore") -> 980
            src.contains("bangalore") && dst.contains("mumbai") -> 980
            src.contains("delhi") && dst.contains("kolkata") -> 1440
            src.contains("kolkata") && dst.contains("delhi") -> 1440
            src.contains("bangalore") && dst.contains("hyderabad") -> 570
            src.contains("hyderabad") && dst.contains("bangalore") -> 570
            src.contains("mumbai") && dst.contains("pune") -> 150
            src.contains("pune") && dst.contains("mumbai") -> 150
            src.contains("ahmedabad") && dst.contains("mumbai") -> 530
            src.contains("mumbai") && dst.contains("ahmedabad") -> 530
            else -> 420 // Generic fallback
        }
    }
}
