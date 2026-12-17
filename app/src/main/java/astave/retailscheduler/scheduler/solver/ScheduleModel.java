package astave.retailscheduler.scheduler.solver;

import com.google.ortools.sat.CpModel;
import com.google.ortools.sat.IntVar;
import com.google.ortools.sat.LinearArgument;
import com.google.ortools.sat.LinearExpr;

import astave.retailscheduler.scheduler.model.CoverageRule;
import astave.retailscheduler.scheduler.model.Day;
import astave.retailscheduler.scheduler.model.ScheduleConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ScheduleModel {

    private final ScheduleConfig config;
    private final List<PossibleShift> possibleShifts;
    private List<CoverageVariable> coverageVariables;

    private final CpModel model;

    private final IntVar[] worked;

    public ScheduleModel(ScheduleConfig config, List<PossibleShift> possibleShifts) {
        this.config = config;
        this.possibleShifts = possibleShifts;

        this.model = new CpModel();
        this.worked = new IntVar[possibleShifts.size()];

        createDecisionVariables();

        addNoOverlapConstraints();
        addNoSplitShiftConstraints();
        addEmployeeHourConstraints();
        addMaximumFiveShiftsConstraint();
        addWeeklyBudgetConstraint();
        addRestConstraints();

        this.coverageVariables = addCoverageConstraints();
    }

    public List<CoverageVariable> coverageVariables() {
        return coverageVariables;
    }

    private void createDecisionVariables() {
        for (int i = 0; i < possibleShifts.size(); i++) {
            PossibleShift shift = possibleShifts.get(i);

            worked[i] = model.newBoolVar("worked_" + shift.employeeIndex() + "_" + i);
        }
    }

    public CpModel model() {
        return model;
    }

    public IntVar[] worked() {
        return worked;
    }

    private static boolean shiftsOverlap(PossibleShift first, PossibleShift second) {
        if (first.dayIndex() != second.dayIndex()) {
            return false;
        }

        return first.startSlot() < second.endSlot()
                && second.startSlot() < first.endSlot();
    }

    private void addNoOverlapConstraints() {

        for (int employeeIndex = 0; employeeIndex < config.employees().size(); employeeIndex++) {

            for (int firstIndex = 0; firstIndex < possibleShifts.size(); firstIndex++) {

                PossibleShift first = possibleShifts.get(firstIndex);

                if (first.employeeIndex() != employeeIndex) {
                    continue;
                }

                for (int secondIndex = firstIndex + 1; secondIndex < possibleShifts.size(); secondIndex++) {

                    PossibleShift second = possibleShifts.get(secondIndex);

                    if (second.employeeIndex() != employeeIndex) {
                        continue;
                    }

                    if (shiftsOverlap(first, second)) {
                        model.addLessOrEqual(LinearExpr.sum(new LinearArgument[]{worked[firstIndex], worked[secondIndex]}), 1);
                    }
                }
            }
        }
    }

    private void addEmployeeHourConstraints() {

        for (int employeeIndex = 0; employeeIndex < config.employees().size(); employeeIndex++) {

            var employee = config.employees().get(employeeIndex);

            List<LinearExpr> terms = new java.util.ArrayList<>();

            for (int shiftIndex = 0; shiftIndex < possibleShifts.size(); shiftIndex++) {

                PossibleShift shift = possibleShifts.get(shiftIndex);

                if (shift.employeeIndex() != employeeIndex) {
                    continue;
                }

                terms.add(LinearExpr.term(worked[shiftIndex], shift.durationSlots()));
            }

            model.addLessOrEqual(LinearExpr.sum(terms.toArray(new LinearExpr[0])), TimeSlots.hoursToSlots(employee.maxHoursPerWeek()));
        }
    }

    private void addMaximumFiveShiftsConstraint() {

        for (int employeeIndex = 0; employeeIndex < config.employees().size(); employeeIndex++) {

            List<LinearArgument> shiftsForEmployee =
                    new ArrayList<>();

            for (int shiftIndex = 0; shiftIndex < possibleShifts.size(); shiftIndex++) {

                PossibleShift shift = possibleShifts.get(shiftIndex);

                if (shift.employeeIndex() == employeeIndex) {
                    shiftsForEmployee.add(worked[shiftIndex]);
                }
            }

            model.addLessOrEqual(LinearExpr.sum(shiftsForEmployee.toArray(new LinearArgument[0])), 5);
        }
    }

    private void addNoSplitShiftConstraints() {

        for (int employeeIndex = 0; employeeIndex < config.employees().size(); employeeIndex++) {

            for (int dayIndex = 0; dayIndex < 7; dayIndex++) {

                List<LinearArgument> shiftsForDay = new ArrayList<>();

                for (int shiftIndex = 0; shiftIndex < possibleShifts.size(); shiftIndex++) {

                    PossibleShift shift = possibleShifts.get(shiftIndex);

                    if (shift.employeeIndex() == employeeIndex && shift.dayIndex() == dayIndex) {

                        shiftsForDay.add(worked[shiftIndex]);
                    }
                }

                model.addLessOrEqual(LinearExpr.sum(shiftsForDay.toArray(new LinearArgument[0])), 1);
            }
        }
    }

    private void addWeeklyBudgetConstraint() {

        List<LinearExpr> terms = new java.util.ArrayList<>();

        for (int shiftIndex = 0; shiftIndex < possibleShifts.size(); shiftIndex++) {

            PossibleShift shift = possibleShifts.get(shiftIndex);

            terms.add(LinearExpr.term(worked[shiftIndex], shift.durationSlots()));
        }

        model.addLessOrEqual(LinearExpr.sum(terms.toArray(new LinearExpr[0])), TimeSlots.hoursToSlots(config.weeklyBudgetHours()));
    }

    private static boolean violatesRestRequirements(PossibleShift first, PossibleShift second, int minimumRestSlots) {
        if (first.employeeIndex() != second.employeeIndex()) {
            return false;
        }

        int week = TimeSlots.SLOTS_PER_WEEK;

        int firstEnd = first.absoluteEnd();

        int secondStart = second.absoluteStart();

        int forwardRest = secondStart - firstEnd;

        if (forwardRest < 0) {
            forwardRest += week;
        }

        return forwardRest < minimumRestSlots;
    }

    private void addRestConstraints() {

        int minimumRestSlots = TimeSlots.hoursToSlots(config.minRestHours());

        for (int firstIndex = 0; firstIndex < possibleShifts.size(); firstIndex++) {

            PossibleShift first = possibleShifts.get(firstIndex);

            for (int secondIndex = firstIndex + 1; secondIndex < possibleShifts.size(); secondIndex++) {

                PossibleShift second = possibleShifts.get(secondIndex);

                if (violatesRestRequirements(first, second, minimumRestSlots)) {

                    model.addLessOrEqual(LinearExpr.sum(new LinearArgument[]{worked[firstIndex], worked[secondIndex]}), 1);
                }
            }
        }
    }

    private static boolean shiftCoversSlot(PossibleShift shift, int dayIndex, int slot) {
        return shift.dayIndex() == dayIndex && shift.startSlot() <= slot && slot < shift.endSlot();
    }

    private List<CoverageRule>
    applicableRequirements(int dayIndex, int slot) {
        Day day = Day.values()[dayIndex];

        return config.coverage()
                .stream()
                .filter(requirement ->
                        requirement.days().contains(day)
                                && TimeSlots.timeToSlot(
                                requirement.start()
                        ) <= slot
                                && slot < TimeSlots.timeToSlot(
                                requirement.end()
                        )
                )
                .toList();
    }

    private List<CoverageVariable> addCoverageConstraints() {

        List<CoverageVariable> coverageVariables =
                new ArrayList<>();

        int businessOpen = TimeSlots.timeToSlot(config.businessOpen());

        int businessClose = TimeSlots.timeToSlot(config.businessClose());

        for (int dayIndex = 0; dayIndex < 7; dayIndex++) {

            for (int slot = businessOpen; slot < businessClose; slot++) {

                List<CoverageRule> requirements = applicableRequirements(dayIndex, slot);

                if (requirements.isEmpty()) {
                    continue;
                }

                List<Integer> coveringShiftIndices = new ArrayList<>();

                for (int shiftIndex = 0; shiftIndex < possibleShifts.size(); shiftIndex++) {

                    if (shiftCoversSlot(possibleShifts.get(shiftIndex), dayIndex, slot)) {
                        coveringShiftIndices.add(shiftIndex);
                    }
                }

                IntVar actual = model.newIntVar(0, coveringShiftIndices.size(), "covering_actual_" + dayIndex + "_" + slot);

                LinearArgument[] actualTerms = new LinearArgument[coveringShiftIndices.size()];

                for (int i = 0; i < coveringShiftIndices.size(); i++) {

                    actualTerms[i] = worked[coveringShiftIndices.get(i)];
                }

                if (actualTerms.length == 0) {
                    model.addEquality(actual, 0);
                } else {
                    model.addEquality(actual, LinearExpr.sum(actualTerms));
                }

                for (int requirementIndex = 0; requirementIndex < requirements.size(); requirementIndex++) {

                    CoverageRule requirement = requirements.get(requirementIndex);

                    // Hard minimum.
                    model.addGreaterOrEqual(actual, requirement.minimum());

                    // Soft target.
                    IntVar rewarded = model.newIntVar(0, requirement.target(), "coverage_reward_" + dayIndex + "_" + slot + "_" + requirementIndex);

                    model.addMinEquality(rewarded, new LinearArgument[]{actual, model.newConstant(requirement.target())});

                    coverageVariables.add(new CoverageVariable(requirement, dayIndex, slot, rewarded));
                }
            }
        }

        return List.copyOf(coverageVariables);
    }

}
