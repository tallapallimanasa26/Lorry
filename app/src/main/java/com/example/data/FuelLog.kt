package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "fuel_logs")
data class FuelLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dateTime: Long = System.currentTimeMillis(),
    val liters: Double,
    val odometer: Double,
    val totalCost: Double,
    val locationName: String,
    val notes: String = ""
) {
    // Computed value for fuel efficiency
    // If we have a sequence of logs, we can calculate (OdometerCurrent - OdometerPrevious) / Liters.
    // For single-log estimation or simple tracker, we can also store the average KM per liter directly or let ViewModel calculate details.
}
