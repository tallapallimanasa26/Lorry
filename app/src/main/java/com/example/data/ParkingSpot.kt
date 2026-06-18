package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "parking_spots")
data class ParkingSpot(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val highway: String,
    val cityState: String,
    val latitude: Double,
    val longitude: Double,
    val totalSlots: Int,
    val availableSlots: Int,
    val rating: Float, // 1 to 5
    val hasCCTV: Boolean = true,
    val hasFencing: Boolean = true,
    val hasDhaba: Boolean = true,
    val hasShower: Boolean = true,
    val hasMechanic: Boolean = false,
    val isFavorite: Boolean = false,
    val alertMessage: String = "" // Optional alert, e.g. "Congested - 1 spot left!"
)
