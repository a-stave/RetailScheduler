package astave.retailscheduler.scheduler.model;


import java.time.LocalTime;
import java.util.List;

public record CoverageRule(
        String name,
        List<Day> days,
        LocalTime start,
        LocalTime end,
        int minimum,
        int target,
        int objectiveWeight
) {
    public CoverageRule {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Coverage rule name cannot be empty");
        }

        if (days == null) {
            days = List.of();
        } else {
            days = List.copyOf(days);
        }

        if (minimum < 0) {
            throw new IllegalArgumentException("Minimum coverage cannot be negative");
        }

        if (target < 0) {
            throw new IllegalArgumentException("Target coverage cannot be negative");
        }

        if (objectiveWeight < 0) {
            throw new IllegalArgumentException("Objective weight cannot be negative");
        }

        if (target < minimum) {
            throw new IllegalArgumentException(
                    "Target coverage cannot be less than minimum"
            );
        }

        if (start == null || end == null) {
            throw new IllegalArgumentException(
                    "Rule start and end time cannot be null"
            );
        }

        if (!end.isAfter(start)) {
            throw new IllegalArgumentException(
                    "Rule cannot end before it starts"
            );
        }
    }

    public CoverageRule(
            String name,
            List<Day> days,
            LocalTime start,
            LocalTime end
    ) {
        this(name, days, start, end, 1, 1, 1);
    }
}