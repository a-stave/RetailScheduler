package astave.retailscheduler.data.repository

import android.content.Context
import astave.retailscheduler.data.local.*
import astave.retailscheduler.scheduler.model.*
import astave.retailscheduler.serialization.SavedSchedule
import astave.retailscheduler.serialization.ScheduleJson
import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalTime
import java.util.Arrays

class ScheduleRepository(context: Context) {

    private val db = AppDatabase.getInstance(context)
    private val storeConfigDao = db.storeConfigDao()
    private val employeeDao = db.employeeDao()
    private val coverageRuleDao = db.coverageRuleDao()
    private val scheduleRecordDao = db.scheduleRecordDao()

    private val objectMapper = ObjectMapper().registerModule(JavaTimeModule())

    suspend fun loadScheduleConfig(): ScheduleConfig = withContext(Dispatchers.IO) {
        val configEntity = storeConfigDao.getConfig() ?: StoreConfigEntity()
        val employeeEntities = employeeDao.getAll()
        val coverageEntities = coverageRuleDao.getAll()

        val employees = if (employeeEntities.isEmpty()) {
            getDefaultEmployees().also { defaultList ->
                saveEmployees(defaultList)
            }
        } else {
            employeeEntities.map { entity ->
                val availabilities: List<Availability> = try {
                    objectMapper.readValue(entity.availabilityJson, object : TypeReference<List<Availability>>() {})
                } catch (e: Exception) {
                    emptyList()
                }
                Employee(entity.id, entity.name, availabilities, entity.maxHoursPerWeek)
            }
        }

        val coverageRules = if (coverageEntities.isEmpty()) {
            getDefaultCoverageRules().also { defaultRules ->
                saveCoverageRules(defaultRules)
            }
        } else {
            coverageEntities.map { entity ->
                val days = entity.activeDaysCsv.split(",")
                    .filter { it.isNotBlank() }
                    .map { Day.valueOf(it.trim()) }
                val start = LocalTime.parse(entity.startTime)
                val end = LocalTime.parse(entity.endTime)
                CoverageRule(entity.name, days, start, end, entity.minimum, entity.target, entity.objectiveWeight)
            }
        }

        ScheduleConfig(
            LocalTime.parse(configEntity.businessOpen),
            LocalTime.parse(configEntity.businessClose),
            configEntity.minShiftHours,
            configEntity.maxShiftHours,
            configEntity.minRestHours,
            configEntity.weeklyBudgetHours,
            employees,
            coverageRules
        )
    }

    suspend fun saveStoreSettings(
        businessOpen: LocalTime,
        businessClose: LocalTime,
        minShiftHours: Double,
        maxShiftHours: Double,
        minRestHours: Double,
        weeklyBudgetHours: Double
    ) = withContext(Dispatchers.IO) {
        val entity = StoreConfigEntity(
            id = 1,
            businessOpen = businessOpen.toString(),
            businessClose = businessClose.toString(),
            minShiftHours = minShiftHours,
            maxShiftHours = maxShiftHours,
            minRestHours = minRestHours,
            weeklyBudgetHours = weeklyBudgetHours
        )
        storeConfigDao.saveConfig(entity)
    }

    suspend fun saveEmployees(employees: List<Employee>) = withContext(Dispatchers.IO) {
        employeeDao.clear()
        val entities = employees.map { emp ->
            val availJson = objectMapper.writeValueAsString(emp.availability())
            EmployeeEntity(emp.id(), emp.name(), emp.maxHoursPerWeek(), availJson)
        }
        employeeDao.insertAll(entities)
    }

    suspend fun saveCoverageRules(rules: List<CoverageRule>) = withContext(Dispatchers.IO) {
        coverageRuleDao.clear()
        val entities = rules.mapIndexed { index, rule ->
            val daysCsv = rule.days().joinToString(",") { it.name }
            CoverageRuleEntity(
                id = index + 1,
                name = rule.name(),
                activeDaysCsv = daysCsv,
                startTime = rule.start().toString(),
                endTime = rule.end().toString(),
                minimum = rule.minimum(),
                target = rule.target(),
                objectiveWeight = rule.objectiveWeight()
            )
        }
        coverageRuleDao.insertAll(entities)
    }

    suspend fun saveLatestScheduleResult(result: ScheduleResult) = withContext(Dispatchers.IO) {
        val json = objectMapper.writeValueAsString(result)
        val record = ScheduleRecordEntity(
            id = 1,
            timestamp = System.currentTimeMillis(),
            feasible = result.feasible(),
            totalHours = result.totalHours(),
            scheduleResultJson = json,
            errorMessage = result.error()
        )
        scheduleRecordDao.saveRecord(record)
    }

    suspend fun loadLatestScheduleResult(): ScheduleResult? = withContext(Dispatchers.IO) {
        val record = scheduleRecordDao.getLatestRecord() ?: return@withContext null
        try {
            objectMapper.readValue(record.scheduleResultJson, ScheduleResult::class.java)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun resetToDefaultDemoData(): ScheduleConfig = withContext(Dispatchers.IO) {
        val defaultOpen = LocalTime.of(8, 0)
        val defaultClose = LocalTime.of(20, 0)
        saveStoreSettings(defaultOpen, defaultClose, 4.0, 8.0, 12.0, 160.0)
        saveEmployees(getDefaultEmployees())
        saveCoverageRules(getDefaultCoverageRules())
        scheduleRecordDao.clear()
        loadScheduleConfig()
    }

    suspend fun exportToJson(config: ScheduleConfig, result: ScheduleResult?): String = withContext(Dispatchers.IO) {
        val saved = SavedSchedule(config, result)
        ScheduleJson.toJson(saved)
    }

    suspend fun importFromJson(jsonString: String): SavedSchedule = withContext(Dispatchers.IO) {
        val saved = ScheduleJson.fromJson(jsonString, SavedSchedule::class.java)
        saveStoreSettings(
            saved.config().businessOpen(),
            saved.config().businessClose(),
            saved.config().minShiftHours(),
            saved.config().maxShiftHours(),
            saved.config().minRestHours(),
            saved.config().weeklyBudgetHours()
        )
        saveEmployees(saved.config().employees())
        saveCoverageRules(saved.config().coverage())
        if (saved.result() != null) {
            saveLatestScheduleResult(saved.result())
        }
        saved
    }

    private fun getDefaultEmployees(): List<Employee> {
        return listOf(
            Employee(
                "boss",
                "Bossman",
                listOf(
                    Availability(Day.SUNDAY, LocalTime.of(4, 0), LocalTime.of(20, 0)),
                    Availability(Day.MONDAY, LocalTime.of(4, 0), LocalTime.of(20, 0)),
                    Availability(Day.TUESDAY, LocalTime.of(4, 0), LocalTime.of(20, 0)),
                    Availability(Day.WEDNESDAY, LocalTime.of(4, 0), LocalTime.of(20, 0)),
                    Availability(Day.THURSDAY, LocalTime.of(4, 0), LocalTime.of(20, 0)),
                    Availability(Day.FRIDAY, LocalTime.of(4, 0), LocalTime.of(20, 0)),
                    Availability(Day.SATURDAY, LocalTime.of(4, 0), LocalTime.of(20, 0))
                ),
                40.0
            ),
            Employee(
                "mainCloser",
                "Wally",
                listOf(
                    Availability(Day.SUNDAY, LocalTime.of(12, 0), LocalTime.of(21, 0)),
                    Availability(Day.MONDAY, LocalTime.of(12, 0), LocalTime.of(21, 0)),
                    Availability(Day.TUESDAY, LocalTime.of(12, 0), LocalTime.of(21, 0)),
                    Availability(Day.WEDNESDAY, LocalTime.of(12, 0), LocalTime.of(21, 0)),
                    Availability(Day.THURSDAY, LocalTime.of(12, 0), LocalTime.of(21, 0)),
                    Availability(Day.FRIDAY, LocalTime.of(12, 0), LocalTime.of(21, 0)),
                    Availability(Day.SATURDAY, LocalTime.of(12, 0), LocalTime.of(21, 0))
                ),
                32.0
            ),
            Employee(
                "mainOpener",
                "James",
                listOf(
                    Availability(Day.SUNDAY, LocalTime.of(4, 0), LocalTime.of(16, 0)),
                    Availability(Day.MONDAY, LocalTime.of(4, 0), LocalTime.of(16, 0)),
                    Availability(Day.TUESDAY, LocalTime.of(4, 0), LocalTime.of(16, 0)),
                    Availability(Day.WEDNESDAY, LocalTime.of(4, 0), LocalTime.of(16, 0)),
                    Availability(Day.THURSDAY, LocalTime.of(4, 0), LocalTime.of(16, 0)),
                    Availability(Day.FRIDAY, LocalTime.of(4, 0), LocalTime.of(16, 0)),
                    Availability(Day.SATURDAY, LocalTime.of(4, 0), LocalTime.of(16, 0))
                ),
                30.0
            ),
            Employee(
                "asstBoss",
                "Ames",
                listOf(
                    Availability(Day.SUNDAY, LocalTime.of(4, 0), LocalTime.of(20, 0)),
                    Availability(Day.MONDAY, LocalTime.of(4, 0), LocalTime.of(20, 0)),
                    Availability(Day.TUESDAY, LocalTime.of(4, 0), LocalTime.of(20, 0)),
                    Availability(Day.WEDNESDAY, LocalTime.of(4, 0), LocalTime.of(20, 0)),
                    Availability(Day.THURSDAY, LocalTime.of(4, 0), LocalTime.of(20, 0)),
                    Availability(Day.FRIDAY, LocalTime.of(4, 0), LocalTime.of(20, 0)),
                    Availability(Day.SATURDAY, LocalTime.of(4, 0), LocalTime.of(20, 0))
                ),
                30.0
            )
        )
    }

    private fun getDefaultCoverageRules(): List<CoverageRule> {
        val allDays = Day.values().toList()
        return listOf(
            CoverageRule("Opening", allDays, LocalTime.of(8, 0), LocalTime.of(12, 0), 1, 2, 5),
            CoverageRule("Midday Rush", allDays, LocalTime.of(12, 0), LocalTime.of(16, 0), 2, 3, 10),
            CoverageRule("Closing", allDays, LocalTime.of(16, 0), LocalTime.of(20, 0), 1, 2, 5)
        )
    }
}
