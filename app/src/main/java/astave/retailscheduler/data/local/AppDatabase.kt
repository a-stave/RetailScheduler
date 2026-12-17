package astave.retailscheduler.data.local

import android.content.Context
import androidx.room.*
import astave.retailscheduler.scheduler.model.Day
import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import java.time.LocalTime

// -------------------------------------------------------------
// Entities
// -------------------------------------------------------------

@Entity(tableName = "store_config")
data class StoreConfigEntity(
    @PrimaryKey val id: Int = 1,
    val storeName: String = "Retail Store",
    val businessOpen: String = "08:00",
    val businessClose: String = "20:00",
    val minShiftHours: Double = 4.0,
    val maxShiftHours: Double = 8.0,
    val minRestHours: Double = 12.0,
    val weeklyBudgetHours: Double = 160.0
)

@Entity(tableName = "employees")
data class EmployeeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val maxHoursPerWeek: Double,
    val availabilityJson: String // serialized list of Availability
)

@Entity(tableName = "coverage_rules")
data class CoverageRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val activeDaysCsv: String, // e.g. "MONDAY,TUESDAY,WEDNESDAY"
    val startTime: String,     // "08:00"
    val endTime: String,       // "16:00"
    val minimum: Int,
    val target: Int,
    val objectiveWeight: Int
)

@Entity(tableName = "saved_schedule_records")
data class ScheduleRecordEntity(
    @PrimaryKey val id: Int = 1,
    val timestamp: Long = System.currentTimeMillis(),
    val feasible: Boolean,
    val totalHours: Double,
    val scheduleResultJson: String,
    val errorMessage: String? = null
)

// -------------------------------------------------------------
// DAOs
// -------------------------------------------------------------

@Dao
interface StoreConfigDao {
    @Query("SELECT * FROM store_config WHERE id = 1 LIMIT 1")
    suspend fun getConfig(): StoreConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveConfig(config: StoreConfigEntity)
}

@Dao
interface EmployeeDao {
    @Query("SELECT * FROM employees ORDER BY name ASC")
    suspend fun getAll(): List<EmployeeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(employee: EmployeeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(employees: List<EmployeeEntity>)

    @Delete
    suspend fun delete(employee: EmployeeEntity)

    @Query("DELETE FROM employees")
    suspend fun clear()
}

@Dao
interface CoverageRuleDao {
    @Query("SELECT * FROM coverage_rules ORDER BY id ASC")
    suspend fun getAll(): List<CoverageRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(rule: CoverageRuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rules: List<CoverageRuleEntity>)

    @Delete
    suspend fun delete(rule: CoverageRuleEntity)

    @Query("DELETE FROM coverage_rules")
    suspend fun clear()
}

@Dao
interface ScheduleRecordDao {
    @Query("SELECT * FROM saved_schedule_records WHERE id = 1 LIMIT 1")
    suspend fun getLatestRecord(): ScheduleRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveRecord(record: ScheduleRecordEntity)

    @Query("DELETE FROM saved_schedule_records")
    suspend fun clear()
}

// -------------------------------------------------------------
// Room Database
// -------------------------------------------------------------

@Database(
    entities = [
        StoreConfigEntity::class,
        EmployeeEntity::class,
        CoverageRuleEntity::class,
        ScheduleRecordEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun storeConfigDao(): StoreConfigDao
    abstract fun employeeDao(): EmployeeDao
    abstract fun coverageRuleDao(): CoverageRuleDao
    abstract fun scheduleRecordDao(): ScheduleRecordDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "retail_scheduler.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
