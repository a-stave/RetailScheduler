package astave.retailscheduler.scheduler.solver;

import astave.retailscheduler.scheduler.model.Availability;
import astave.retailscheduler.scheduler.model.Employee;
import astave.retailscheduler.scheduler.model.ScheduleConfig;

import java.util.ArrayList;
import java.util.List;

public final class ShiftGenerator {

    private ShiftGenerator() {
        // Utility class; do not instantiate.
    }

    public static List<PossibleShift> generate(ScheduleConfig config) {
        List<PossibleShift> possibleShifts = new ArrayList<>();

        int businessOpen = TimeSlots.timeToSlot(config.businessOpen());
        int businessClose = TimeSlots.timeToSlot(config.businessClose());
        int minimumShift = TimeSlots.hoursToSlots(config.minShiftHours());
        int maximumShift = TimeSlots.hoursToSlots(config.maxShiftHours());

        for (int employeeIndex = 0; employeeIndex < config.employees().size(); employeeIndex++) {
            Employee employee = config.employees().get(employeeIndex);

            for (int dayIndex = 0; dayIndex < 7; dayIndex++) {

                for (int startSlot = businessOpen; startSlot < businessClose; startSlot++) {

                    for (int duration = minimumShift; duration <= maximumShift; duration++) {

                        int endSlot = startSlot + duration;

                        if (endSlot > businessClose) { break; }

                        if (employeeCanWorkShift(employee, dayIndex, startSlot, endSlot)) {
                            possibleShifts.add(new PossibleShift(employeeIndex, dayIndex, startSlot, endSlot));
                        }
                    }
                }
            }
        }

        return List.copyOf(possibleShifts);
    }

    private static boolean employeeCanWorkShift(Employee employee, int dayIndex, int startSlot, int endSlot) {
        return employee.availability()
                .stream()
                .anyMatch(availability ->
                        availabilityCoversShift(availability, dayIndex, startSlot, endSlot)
                );
    }

    private static boolean availabilityCoversShift(Availability availability, int dayIndex, int startSlot, int endSlot) {
        if (availability.day().index() != dayIndex) {
            return false;
        }

        int availabilityStart = TimeSlots.timeToSlot(availability.start());

        int availabilityEnd = TimeSlots.timeToSlot(availability.end());

        return startSlot >= availabilityStart && endSlot <= availabilityEnd;
    }
}
