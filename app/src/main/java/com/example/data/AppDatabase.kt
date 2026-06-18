package com.example.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

// --- DAOs ---

@Dao
interface FuelDao {
    @Query("SELECT * FROM fuel_logs ORDER BY dateTime DESC")
    fun getAllLogs(): Flow<List<FuelLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: FuelLog)

    @Query("DELETE FROM fuel_logs WHERE id = :id")
    suspend fun deleteLogById(id: Int)

    @Query("DELETE FROM fuel_logs")
    suspend fun clearAllLogs()
}

@Dao
interface ParkingDao {
    @Query("SELECT * FROM parking_spots ORDER BY id ASC")
    fun getAllSpots(): Flow<List<ParkingSpot>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpot(spot: ParkingSpot)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(spots: List<ParkingSpot>)

    @Update
    suspend fun updateSpot(spot: ParkingSpot)

    @Query("SELECT COUNT(*) FROM parking_spots")
    suspend fun getCount(): Int

    @Query("UPDATE parking_spots SET isFavorite = :isFav WHERE id = :id")
    suspend fun toggleFavorite(id: Int, isFav: Boolean)
}

@Dao
interface RouteDao {
    @Query("SELECT * FROM route_plans ORDER BY dateCreated DESC")
    fun getAllPlans(): Flow<List<RoutePlan>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlan(plan: RoutePlan)

    @Query("DELETE FROM route_plans WHERE id = :id")
    suspend fun deletePlanById(id: Int)
}

// --- Database Class ---

@Database(entities = [FuelLog::class, ParkingSpot::class, RoutePlan::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun fuelDao(): FuelDao
    abstract fun parkingDao(): ParkingDao
    abstract fun routeDao(): RouteDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "lorry_fuel_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
