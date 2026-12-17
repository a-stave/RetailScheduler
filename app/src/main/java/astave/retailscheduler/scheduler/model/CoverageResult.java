package astave.retailscheduler.scheduler.model;


import java.time.LocalTime;

public record CoverageResult(String name, Day day, LocalTime time, int minimum, int target, int actual) {
    public boolean minimumMet() {
        return actual >= minimum;
    }

    public boolean targetMet() {
        return actual >= target;
    }

    public int minimumShortage() {
        return Math.max(0, minimum - actual);
    }

    public int targetShortage() {
        return Math.max(0, target - actual);
    }
}
