package astave.retailscheduler.scheduler.model;

import java.time.LocalTime;

public record Availability(Day day, LocalTime start, LocalTime end) {
    public Availability {
        if (start == null || end == null) {
            throw new IllegalArgumentException("Availability start and end cannot be null");
        }

        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("Availability start must be before end");
        }
    }
}
