package astave.retailscheduler.scheduler.model;

import java.util.List;
import java.util.Map;

public record ScheduleResult(boolean feasible, List<Shift> shifts, List<CoverageResult> coverage, Map<String, Integer> optimizationValues, String error) {
    public ScheduleResult {
        shifts = shifts == null ? List.of() : List.copyOf(shifts);
        coverage = coverage == null ? List.of() : List.copyOf(coverage);
        optimizationValues = optimizationValues == null ? Map.of() : Map.copyOf(optimizationValues);
    }

    public List<Shift> shiftsForEmployees(String employeeId) {
        return shifts.stream()
                .filter(shift -> shift.employeeId().equals(employeeId))
                .toList();
    }

    public double totalHours() {
        return shifts.stream()
                .mapToDouble(Shift::hours).sum();
    }

    public List<CoverageResult> minimumCoverageViolations() {
        return coverage.stream()
                .filter(result -> !result.minimumMet())
                .toList();
    }

    public List<CoverageResult> belowTarget() {
        return coverage.stream()
                .filter(result -> result.minimumMet() && !result.targetMet())
                .toList();
    }
}
