package astave.retailscheduler.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import astave.retailscheduler.data.repository.ScheduleRepository
import astave.retailscheduler.scheduler.model.*
import astave.retailscheduler.scheduler.solver.ScheduleSolver
import astave.retailscheduler.scheduler.solver.TimeSlots
import com.google.ortools.Loader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalTime
import java.time.temporal.ChronoUnit

data class ScheduleUiState(
    val config: ScheduleConfig? = null,
    val result: ScheduleResult? = null,
    val isSolving: Boolean = false,
    val solverTimeSeconds: Int = 0,
    val showInfeasibleDialog: Boolean = false,
    val infeasibleReason: String = "",
    val selectedDay: Day = Day.MONDAY,
    val viewMode: ScheduleViewMode = ScheduleViewMode.GANTT,
    val statusMessage: String? = null
)

enum class ScheduleViewMode {
    EMPLOYEE_ACCORDION,
    GANTT
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ScheduleRepository(application)

    private val _uiState = MutableStateFlow(ScheduleUiState())
    val uiState: StateFlow<ScheduleUiState> = _uiState.asStateFlow()

    private var solveJob: Job? = null

    init {
        // Asynchronously ensure OR-Tools native libraries are loaded
        viewModelScope.launch(Dispatchers.IO) {
            try {
                Loader.loadNativeLibraries()
            } catch (e: Throwable) {
                // If already loaded or on certain environments
            }
            loadData()
        }
    }

    fun loadData() {
        viewModelScope.launch {
            val config = repository.loadScheduleConfig()
            val savedResult = repository.loadLatestScheduleResult()
            _uiState.value = _uiState.value.copy(
                config = config,
                result = savedResult
            )
        }
    }

    fun setViewMode(mode: ScheduleViewMode) {
        _uiState.value = _uiState.value.copy(viewMode = mode)
    }

    fun setSelectedDay(day: Day) {
        _uiState.value = _uiState.value.copy(selectedDay = day)
    }

    fun dismissInfeasibleDialog() {
        _uiState.value = _uiState.value.copy(showInfeasibleDialog = false)
    }

    fun generateSchedule() {
        val config = _uiState.value.config ?: return
        if (_uiState.value.isSolving) return

        _uiState.value = _uiState.value.copy(
            isSolving = true,
            solverTimeSeconds = 0
        )

        solveJob = viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.Default) {
                    ScheduleSolver.solve(config)
                }
                repository.saveLatestScheduleResult(result)

                if (result.feasible()) {
                    _uiState.value = _uiState.value.copy(
                        isSolving = false,
                        result = result,
                        statusMessage = "Optimal schedule successfully generated!"
                    )
                } else {
                    val diagnosis = diagnoseInfeasibility(config, result)
                    _uiState.value = _uiState.value.copy(
                        isSolving = false,
                        result = result,
                        showInfeasibleDialog = true,
                        infeasibleReason = diagnosis
                    )
                }
            } catch (e: CancellationException) {
                _uiState.value = _uiState.value.copy(
                    isSolving = false,
                    statusMessage = "Schedule generation cancelled."
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSolving = false,
                    showInfeasibleDialog = true,
                    infeasibleReason = "Error executing solver: ${e.message}"
                )
            }
        }
    }

    fun cancelSolving() {
        solveJob?.cancel()
        _uiState.value = _uiState.value.copy(isSolving = false)
    }

    /**
     * Manual shift tweaking workflow (Section 5.2):
     * Allows managers to add, modify, or remove shifts after generation with live recalculation.
     */
    fun addOrUpdateManualShift(newShift: Shift, oldShift: Shift? = null) {
        val currentResult = _uiState.value.result ?: return
        val currentShifts = ArrayList(currentResult.shifts())

        if (oldShift != null) {
            currentShifts.remove(oldShift)
        }
        currentShifts.add(newShift)

        // Live recalculation of total hours
        val updatedTotalHours = currentShifts.sumOf { it.hours() }

        // Recalculate coverage for all slots
        val updatedCoverage = recalculateCoverage(currentShifts, _uiState.value.config)

        val updatedResult = ScheduleResult(
            true,
            currentShifts,
            updatedCoverage,
            currentResult.optimizationValues(),
            null
        )

        _uiState.value = _uiState.value.copy(
            result = updatedResult,
            statusMessage = "Shift updated. Recalculated total: ${updatedTotalHours}h"
        )

        viewModelScope.launch {
            repository.saveLatestScheduleResult(updatedResult)
        }
    }

    fun deleteManualShift(shiftToDelete: Shift) {
        val currentResult = _uiState.value.result ?: return
        val currentShifts = ArrayList(currentResult.shifts())
        currentShifts.remove(shiftToDelete)

        val updatedTotalHours = currentShifts.sumOf { it.hours() }
        val updatedCoverage = recalculateCoverage(currentShifts, _uiState.value.config)

        val updatedResult = ScheduleResult(
            true,
            currentShifts,
            updatedCoverage,
            currentResult.optimizationValues(),
            null
        )

        _uiState.value = _uiState.value.copy(
            result = updatedResult,
            statusMessage = "Shift deleted."
        )

        viewModelScope.launch {
            repository.saveLatestScheduleResult(updatedResult)
        }
    }

    // --- Employee Management ---
    fun addOrUpdateEmployee(employee: Employee) {
        val config = _uiState.value.config ?: return
        val currentList = ArrayList(config.employees().filter { it.id() != employee.id() })
        currentList.add(employee)
        val updatedConfig = configWithEmployees(config, currentList)
        updateConfig(updatedConfig)
    }

    fun deleteEmployee(employee: Employee) {
        val config = _uiState.value.config ?: return
        val currentList = config.employees().filter { it.id() != employee.id() }
        val updatedConfig = configWithEmployees(config, currentList)
        updateConfig(updatedConfig)
    }

    // --- Coverage Rule Management ---
    fun addOrUpdateCoverageRule(rule: CoverageRule, index: Int = -1) {
        val config = _uiState.value.config ?: return
        val currentList = ArrayList(config.coverage())
        if (index in currentList.indices) {
            currentList[index] = rule
        } else {
            currentList.add(rule)
        }
        val updatedConfig = configWithCoverage(config, currentList)
        updateConfig(updatedConfig)
    }

    fun deleteCoverageRule(index: Int) {
        val config = _uiState.value.config ?: return
        val currentList = ArrayList(config.coverage())
        if (index in currentList.indices) {
            currentList.removeAt(index)
            val updatedConfig = configWithCoverage(config, currentList)
            updateConfig(updatedConfig)
        }
    }

    // --- Store Settings Management ---
    fun updateStoreSettings(
        openTime: LocalTime,
        closeTime: LocalTime,
        minShift: Double,
        maxShift: Double,
        minRest: Double,
        budgetHours: Double
    ) {
        val config = _uiState.value.config ?: return
        val updatedConfig = ScheduleConfig(
            openTime,
            closeTime,
            minShift,
            maxShift,
            minRest,
            budgetHours,
            config.employees(),
            config.coverage()
        )
        updateConfig(updatedConfig)
    }

    fun resetDemoData() {
        viewModelScope.launch {
            val config = repository.resetToDefaultDemoData()
            _uiState.value = _uiState.value.copy(
                config = config,
                result = null,
                statusMessage = "Reset to sample store demo configuration."
            )
        }
    }

    suspend fun exportJson(): String {
        val config = _uiState.value.config ?: return ""
        return repository.exportToJson(config, _uiState.value.result)
    }

    fun importJson(jsonContent: String) {
        viewModelScope.launch {
            try {
                val saved = repository.importFromJson(jsonContent)
                _uiState.value = _uiState.value.copy(
                    config = saved.config(),
                    result = saved.result(),
                    statusMessage = "Successfully imported configuration!"
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    statusMessage = "Import failed: ${e.message}"
                )
            }
        }
    }

    private fun updateConfig(newConfig: ScheduleConfig) {
        _uiState.value = _uiState.value.copy(config = newConfig)
        viewModelScope.launch {
            repository.saveStoreSettings(
                newConfig.businessOpen(),
                newConfig.businessClose(),
                newConfig.minShiftHours(),
                newConfig.maxShiftHours(),
                newConfig.minRestHours(),
                newConfig.weeklyBudgetHours()
            )
            repository.saveEmployees(newConfig.employees())
            repository.saveCoverageRules(newConfig.coverage())
        }
    }

    private fun configWithEmployees(config: ScheduleConfig, employees: List<Employee>): ScheduleConfig {
        return ScheduleConfig(
            config.businessOpen(),
            config.businessClose(),
            config.minShiftHours(),
            config.maxShiftHours(),
            config.minRestHours(),
            config.weeklyBudgetHours(),
            employees,
            config.coverage()
        )
    }

    private fun configWithCoverage(config: ScheduleConfig, coverage: List<CoverageRule>): ScheduleConfig {
        return ScheduleConfig(
            config.businessOpen(),
            config.businessClose(),
            config.minShiftHours(),
            config.maxShiftHours(),
            config.minRestHours(),
            config.weeklyBudgetHours(),
            config.employees(),
            coverage
        )
    }

    private fun diagnoseInfeasibility(config: ScheduleConfig, result: ScheduleResult): String {
        // Calculate minimum required hours across all coverage rules
        var minRequiredHours = 0.0
        for (rule in config.coverage()) {
            val ruleHours = ChronoUnit.MINUTES.between(rule.start(), rule.end()) / 60.0
            minRequiredHours += ruleHours * rule.minimum() * rule.days().size
        }

        val totalEmployeeCapacity = config.employees().sumOf { it.maxHoursPerWeek() }

        val sb = StringBuilder()
        if (minRequiredHours > config.weeklyBudgetHours()) {
            sb.append("• Minimum coverage requires ${String.format("%.1f", minRequiredHours)} hours, which exceeds the weekly budget of ${config.weeklyBudgetHours()} hours.\n")
        }
        if (minRequiredHours > totalEmployeeCapacity) {
            sb.append("• Staff capacity (${String.format("%.1f", totalEmployeeCapacity)} hrs total across all employees) is insufficient for minimum coverage requirements (${String.format("%.1f", minRequiredHours)} hrs).\n")
        }
        if (config.employees().isEmpty()) {
            sb.append("• No employees exist in the roster.\n")
        }
        if (sb.isEmpty()) {
            sb.append(result.error() ?: "Constraints could not be jointly satisfied. Check employee availability windows vs coverage rules.")
        }
        return sb.toString().trim()
    }

    private fun recalculateCoverage(shifts: List<Shift>, config: ScheduleConfig?): List<CoverageResult> {
        if (config == null) return emptyList()
        val results = ArrayList<CoverageResult>()

        for (rule in config.coverage()) {
            for (day in rule.days()) {
                var current = rule.start()
                while (current.isBefore(rule.end())) {
                    val targetTime = current
                    val activeStaff = shifts.count { shift ->
                        shift.day() == day &&
                                !shift.start().isAfter(targetTime) &&
                                shift.end().isAfter(targetTime)
                    }

                    results.add(
                        CoverageResult(
                            rule.name(),
                            day,
                            targetTime,
                            rule.minimum(),
                            rule.target(),
                            activeStaff
                        )
                    )
                    current = current.plusMinutes(15)
                }
            }
        }
        return results
    }
}
