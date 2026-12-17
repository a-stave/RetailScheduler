package astave.retailscheduler.scheduler.model;

import java.time.Duration;
import java.time.LocalTime;

public record Shift(String employeeId, Day day, LocalTime start, LocalTime end) {
    public Shift {
        if (employeeId == null || employeeId.isBlank()) {
            throw new IllegalArgumentException("Employee ID cannot be empty");
        }

        if (start == null || end == null) {
            throw new IllegalArgumentException("Start and end time cannot be null");
        }

        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("Start time cannot be after end time");
        }
    }

    public double hours() {
        return Duration.between(start, end).toMinutes() / 60.0;
    }
}