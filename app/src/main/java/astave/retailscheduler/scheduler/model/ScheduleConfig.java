package astave.retailscheduler.scheduler.model;

import java.time.LocalTime;
import java.util.List;

public record ScheduleConfig(LocalTime businessOpen, LocalTime businessClose, double minShiftHours, double maxShiftHours, double minRestHours, double weeklyBudgetHours, List<Employee> employees, List<CoverageRule> coverage) {
    public ScheduleConfig {
        if (businessOpen == null || businessClose == null) {
            throw new IllegalArgumentException("Business hours cannot be null");
        }

        if (!businessClose.isAfter(businessOpen)) {
            throw new IllegalArgumentException("Business close must be after business open");
        }

        if (minShiftHours <= 0) {
            throw new IllegalArgumentException("Minimum shifts must be a positive non-zero number");
        }

        if (maxShiftHours <= 0) {
            throw new IllegalArgumentException("Maximum shifts must be a positive non-zero number");
        }

        if (minRestHours < 0) {
            throw new IllegalArgumentException("Minimum rest hours must be between 0 and 24");
        }

        if (weeklyBudgetHours < 0) {
            throw new IllegalArgumentException("Weekly budget cannot be negative");
        }

        if (maxShiftHours < minShiftHours) {
            throw new IllegalArgumentException("Maximum shifts cannot be less than minimum shifts");
        }

        employees = employees == null ? List.of() : List.copyOf(employees);
        coverage = coverage == null ? List.of() : List.copyOf(coverage);
    }
}