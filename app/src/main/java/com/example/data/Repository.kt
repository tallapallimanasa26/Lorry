package com.example.data

import kotlinx.coroutines.flow.Flow

class LorryRepository(private val db: AppDatabase) {

    val allFuelLogs: Flow<List<FuelLog>> = db.fuelDao().getAllLogs()
    val allParkingSpots: Flow<List<ParkingSpot>> = db.parkingDao().getAllSpots()
    val allRoutePlans: Flow<List<RoutePlan>> = db.routeDao().getAllPlans()

    suspend fun insertFuelLog(log: FuelLog) {
        db.fuelDao().insertLog(log)
    }

    suspend fun deleteFuelLog(id: Int) {
        db.fuelDao().deleteLogById(id)
    }

    suspend fun clearAllFuelLogs() {
        db.fuelDao().clearAllLogs()
    }

    suspend fun updateParkingSpot(spot: ParkingSpot) {
        db.parkingDao().updateSpot(spot)
    }

    suspend fun toggleParkingSpotFavorite(id: Int, isFav: Boolean) {
        db.parkingDao().toggleFavorite(id, isFav)
    }

    suspend fun insertRoutePlan(plan: RoutePlan) {
        db.routeDao().insertPlan(plan)
    }

    suspend fun deleteRoutePlan(id: Int) {
        db.routeDao().deletePlanById(id)
    }

    suspend fun populateDefaultParkingSpotsIfEmpty() {
        val count = db.parkingDao().getCount()
        if (count == 0) {
            val defaultSpots = listOf(
                ParkingSpot(
                    name = "NH-48 Expressway Secure Plaza (Surat)",
                    highway = "NH-48 (Mumbai - Delhi Corridor)",
                    cityState = "Surat, Gujarat",
                    latitude = 21.1702,
                    longitude = 72.8311,
                    totalSlots = 80,
                    availableSlots = 14,
                    rating = 4.8f,
                    hasCCTV = true,
                    hasFencing = true,
                    hasDhaba = true,
                    hasShower = true,
                    hasMechanic = true,
                    alertMessage = "Safe Haven • Guard On-Duty"
                ),
                ParkingSpot(
                    name = "NH-44 Sher-e-Punjab Transit Hub (Jhansi)",
                    highway = "NH-44 (North - South Corridor)",
                    cityState = "Jhansi, Uttar Pradesh",
                    latitude = 25.4484,
                    longitude = 78.5685,
                    totalSlots = 50,
                    availableSlots = 3,
                    rating = 4.5f,
                    hasCCTV = true,
                    hasFencing = true,
                    hasDhaba = true,
                    hasShower = true,
                    hasMechanic = true,
                    alertMessage = "Near Capacity • High Security"
                ),
                ParkingSpot(
                    name = "NH-19 Coal Belt Logistics Stop (Dhanbad)",
                    highway = "NH-19 (Kolkata - Delhi)",
                    cityState = "Dhanbad, Jharkhand",
                    latitude = 23.7957,
                    longitude = 86.4304,
                    totalSlots = 40,
                    availableSlots = 28,
                    rating = 4.1f,
                    hasCCTV = true,
                    hasFencing = true,
                    hasDhaba = true,
                    hasShower = false,
                    hasMechanic = true,
                    alertMessage = "Plenty of parking slots • Guarded Yard"
                ),
                ParkingSpot(
                    name = "NH-44 Southern Highway Depot (Hyderabad)",
                    highway = "NH-44 (Bangalore - Hyderabad segment)",
                    cityState = "Shadnagar, Telangana",
                    latitude = 17.0700,
                    longitude = 78.2000,
                    totalSlots = 65,
                    availableSlots = 8,
                    rating = 4.4f,
                    hasCCTV = true,
                    hasFencing = true,
                    hasDhaba = true,
                    hasShower = true,
                    hasMechanic = false,
                    alertMessage = "Simulated Live Alert: Guard Patrol active"
                ),
                ParkingSpot(
                    name = "Western Ghats Eco Waypoint (Pune Bypass)",
                    highway = "NH-48 (Pune - Bangalore segment)",
                    cityState = "Pune, Maharashtra",
                    latitude = 18.5204,
                    longitude = 73.8567,
                    totalSlots = 30,
                    availableSlots = 1,
                    rating = 4.6f,
                    hasCCTV = true,
                    hasFencing = true,
                    hasDhaba = true,
                    hasShower = true,
                    hasMechanic = true,
                    alertMessage = "Critical Alert: Only 1 spot left! Lock booking now."
                ),
                ParkingSpot(
                    name = "NH-16 Eastern Coast Coromandel Depot",
                    highway = "NH-16 (Kolkata - Chennai)",
                    cityState = "Nellore, Andhra Pradesh",
                    latitude = 14.4426,
                    longitude = 79.9865,
                    totalSlots = 45,
                    availableSlots = 35,
                    rating = 4.2f,
                    hasCCTV = true,
                    hasFencing = false,
                    hasDhaba = true,
                    hasShower = true,
                    hasMechanic = true,
                    alertMessage = "Spacious • Budget Dhabas Nearby"
                )
            )
            db.parkingDao().insertAll(defaultSpots)
        }
    }
}
