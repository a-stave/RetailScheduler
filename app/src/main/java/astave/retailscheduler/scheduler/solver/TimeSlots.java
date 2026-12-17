package astave.retailscheduler.scheduler.solver;

import java.time.LocalTime;

public final class TimeSlots {

    public static final int SLOT_MINUTES = 30;
    public static final int SLOTS_PER_HOUR = 2;
    public static final int SLOTS_PER_DAY = 24 * SLOTS_PER_HOUR;
    public static final int SLOTS_PER_WEEK = 7 * SLOTS_PER_DAY;

    private TimeSlots() {
        // Utility class; do not instantiate.
    }

    public static int timeToSlot(LocalTime time) {
        if (time.getSecond() != 0 || time.getNano() != 0) {
            throw new IllegalArgumentException("Time must be on a 30-minute boundary: " + time);
        }

        if (time.getMinute() != 0 && time.getMinute() != 30) {
            throw new IllegalArgumentException("Time must be on a 30-minute boundary: " + time);
        }

        return time.getHour() * SLOTS_PER_HOUR + time.getMinute() / SLOT_MINUTES;
    }

    public static LocalTime slotToTime(int slot) {
        if (slot < 0 || slot >= SLOTS_PER_DAY) {
            throw new IllegalArgumentException("Slot must be between 0 and 47: " + slot);
        }

        int minutes = slot * SLOT_MINUTES;

        return LocalTime.of(minutes / 60, minutes % 60);
    }

    public static int hoursToSlots(double hours) {
        int slots = (int) Math.round(hours * SLOTS_PER_HOUR);

        if (Math.abs(slots / (double) SLOTS_PER_HOUR - hours) > 1e-9) {
            throw new IllegalArgumentException("Hours must be representable in 30-minute increments: " + hours);
        }

        return slots;
    }
}
