package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "route_plans")
data class RoutePlan(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val source: String,
    val destination: String,
    val distanceKm: Int,
    val estimatedHours: Double,
    val ecoAdviceJson: String, // Stored response tips for fuel efficiency
    val dateCreated: Long = System.currentTimeMillis()
)
