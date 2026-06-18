package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.api.GeminiClient
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*

class LorryViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val repository = LorryRepository(database)

    // Reactive StateFlow from Room
    val fuelLogs: StateFlow<List<FuelLog>> = repository.allFuelLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val parkingSpots: StateFlow<List<ParkingSpot>> = repository.allParkingSpots
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val routePlans: StateFlow<List<RoutePlan>> = repository.allRoutePlans
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // UI States
    private val _activeTab = MutableStateFlow(0) // 0: Dashboard/Logs, 1: Parking, 2: Route Planner
    val activeTab: StateFlow<Int> = _activeTab.asStateFlow()

    private val _routeSource = MutableStateFlow("Mumbai Port")
    val routeSource: StateFlow<String> = _routeSource.asStateFlow()

    private val _routeDestination = MutableStateFlow("Delhi NCR")
    val routeDestination: StateFlow<String> = _routeDestination.asStateFlow()

    private val _cargoWeight = MutableStateFlow("18.0")
    val cargoWeight: StateFlow<String> = _cargoWeight.asStateFlow()

    private val _vehicleModel = MutableStateFlow("Tata Signa 4825.T (16-Wheeler)")
    val vehicleModel: StateFlow<String> = _vehicleModel.asStateFlow()

    private val _isOptimizing = MutableStateFlow(false)
    val isOptimizing: StateFlow<Boolean> = _isOptimizing.asStateFlow()

    private val _optimizationResult = MutableStateFlow<String?>(null)
    val optimizationResult: StateFlow<String?> = _optimizationResult.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedHighwayFilter = MutableStateFlow("ALL")
    val selectedHighwayFilter: StateFlow<String> = _selectedHighwayFilter.asStateFlow()

    init {
        // Prepopulate database with default parking records if first run
        viewModelScope.launch {
            repository.populateDefaultParkingSpotsIfEmpty()
        }
    }

    fun selectTab(tab: Int) {
        _activeTab.value = tab
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setHighwayFilter(filter: String) {
        _selectedHighwayFilter.value = filter
    }

    fun setRouteSource(source: String) {
        _routeSource.value = source
    }

    fun setRouteDestination(destination: String) {
        _routeDestination.value = destination
    }

    fun setCargoWeight(weight: String) {
        _cargoWeight.value = weight
    }

    fun setVehicleModel(model: String) {
        _vehicleModel.value = model
    }

    // Fuel Logging Actions
    fun logFuel(
        liters: Double,
        odometer: Double,
        cost: Double,
        location: String,
        notes: String
    ) {
        viewModelScope.launch {
            val newLog = FuelLog(
                liters = liters,
                odometer = odometer,
                totalCost = cost,
                locationName = if (location.isBlank()) "Highway Station" else location,
                notes = notes
            )
            repository.insertFuelLog(newLog)
        }
    }

    fun deleteFuelLog(id: Int) {
        viewModelScope.launch {
            repository.deleteFuelLog(id)
        }
    }

    fun clearFuelLogs() {
        viewModelScope.launch {
            repository.clearAllFuelLogs()
        }
    }

    // Parking Spot Actions
    fun toggleFavoriteParking(id: Int, isFav: Boolean) {
        viewModelScope.launch {
            repository.toggleParkingSpotFavorite(id, isFav)
        }
    }

    // Simulate parking slot changes (Real-time alert tracker)
    fun simulateRealtimeParkingUpdates() {
        viewModelScope.launch {
            val currentSpots = parkingSpots.value
            if (currentSpots.isNotEmpty()) {
                val randomIndex = Random().nextInt(currentSpots.size)
                val targetSpot = currentSpots[randomIndex]
                
                // Randomly change available slots by +1 or -1
                val offset = if (Random().nextBoolean()) 1 else -1
                var newAvailable = targetSpot.availableSlots + offset
                if (newAvailable < 0) newAvailable = 0
                if (newAvailable > targetSpot.totalSlots) newAvailable = targetSpot.totalSlots

                val alert = when {
                    newAvailable == 1 -> "Emergency Alert: 1 SPOT REMAINING!"
                    newAvailable == 0 -> "Alert: Parking LOT FULL! Find secondary spot."
                    newAvailable < 5 -> "High Booking Demand: ${newAvailable} slots left."
                    else -> "Safe Haven • Guard Patrol Active"
                }

                val updatedSpot = targetSpot.copy(
                    availableSlots = newAvailable,
                    alertMessage = alert
                )
                repository.updateParkingSpot(updatedSpot)
            }
        }
    }

    // Route Optimization Engine (Calls Gemini with fallback integrated)
    fun requestRouteOptimization() {
        viewModelScope.launch {
            _isOptimizing.value = true
            _optimizationResult.value = null
            
            val sourceText = _routeSource.value
            val destText = _routeDestination.value
            val weight = _cargoWeight.value.toDoubleOrNull() ?: 18.0
            val vehicle = _vehicleModel.value

            val result = GeminiClient.optimizeRoute(
                source = sourceText,
                destination = destText,
                cargoWeightTons = weight,
                vehicleModel = vehicle
            )
            
            _optimizationResult.value = result
            _isOptimizing.value = false

            // Save optimization record in Room
            val distance = GeminiClient.estimateDistance(sourceText, destText)
            val hours = distance / 50.0 // average truck speed is ~50 km/h in India
            val plan = RoutePlan(
                source = sourceText,
                destination = destText,
                distanceKm = distance,
                estimatedHours = hours,
                ecoAdviceJson = result
            )
            repository.insertRoutePlan(plan)
        }
    }

    fun removeRoutePlan(id: Int) {
        viewModelScope.launch {
            repository.deleteRoutePlan(id)
        }
    }
}
