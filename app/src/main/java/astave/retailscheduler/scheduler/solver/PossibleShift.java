package astave.retailscheduler.scheduler.solver;

public record PossibleShift(int employeeIndex, int dayIndex, int startSlot, int endSlot) {

    public int durationSlots() {
        return endSlot - startSlot;
    }

    public double durationHours() {
        return durationSlots() / (double) TimeSlots.SLOTS_PER_HOUR;
    }

    public int absoluteStart() {
        return dayIndex * TimeSlots.SLOTS_PER_DAY + startSlot;
    }

    public int absoluteEnd() {
        return dayIndex * TimeSlots.SLOTS_PER_DAY + endSlot;
    }
}
