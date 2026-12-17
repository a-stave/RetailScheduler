package astave.retailscheduler.scheduler.solver;

import com.google.ortools.sat.CpSolver;
import com.google.ortools.sat.CpSolverStatus;
import com.google.ortools.sat.IntVar;
import com.google.ortools.sat.LinearArgument;
import com.google.ortools.sat.LinearExpr;

import astave.retailscheduler.scheduler.model.CoverageResult;
import astave.retailscheduler.scheduler.model.CoverageRule;
import astave.retailscheduler.scheduler.model.Day;
import astave.retailscheduler.scheduler.model.ScheduleConfig;
import astave.retailscheduler.scheduler.model.ScheduleResult;
import astave.retailscheduler.scheduler.model.Shift;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ScheduleSolver {

    public ScheduleResult solve(ScheduleConfig config) {

        long start = System.nanoTime(); // TODO instrumentize the solver 1

        // Generate every shift that could legally be assigned.
        List<PossibleShift> possibleShifts = ShiftGenerator.generate(config);

        long afterGeneration = System.nanoTime(); // TODO instrumentize the solver 2

        if (possibleShifts.isEmpty()) {
            return new ScheduleResult(false, List.of(), List.of(), Map.of(), "No possible shifts could be generated. " + "Check availability, store hours, and shift-length settings.");
        }

        // Build the CP-SAT model.
        ScheduleModel scheduleModel = new ScheduleModel(config, possibleShifts);

        long afterModel = System.nanoTime(); // TODO instrumentize the solver 3

        // Create the solver.
        CpSolver solver = new CpSolver();

        solver.getParameters()
                .setMaxTimeInSeconds(60.0)
                .setNumSearchWorkers(8);

        //TODO simple solve
        LinearExpr objective = buildWeightedObjective(scheduleModel);
        long afterObjective = System.nanoTime();
        scheduleModel.model().maximize(objective);
        long afterModelObjective = System.nanoTime();

        // -------------------------------------------------------------
        // Feasibility
        // -------------------------------------------------------------

        CpSolverStatus status = solver.solve(scheduleModel.model());

        long afterSolve = System.nanoTime(); // TODO instrumentize the solver 4

        if (status != CpSolverStatus.OPTIMAL && status != CpSolverStatus.FEASIBLE) {
            return new ScheduleResult(false, List.of(), List.of(), Map.of(), "No feasible schedule exists under the current " + "hard constraints. Check minimum coverage, " + "availability, budget, and rest rules.");
        }

        Map<String, Integer> optimizationValues = calculateOptimizationValues(scheduleModel, solver);

        // -------------------------------------------------------------
        // Result extraction
        // -------------------------------------------------------------

        List<Shift> shifts = buildShifts(config, possibleShifts, scheduleModel.worked(), solver);
        long afterShifts = System.nanoTime();

        List<CoverageResult> coverage = calculateCoverageResults(config, shifts);
        long afterCoverage = System.nanoTime();

        // TODO instrumentize outputs 5
//        System.out.println("DEBUG:\n Possible shifts: " + possibleShifts.size()
//                        + "\n Shift generation: " + ((afterGeneration - start) / 1_000_000.0) + " ms"
//                        + "\n Model build: " + ((afterModel - afterGeneration) / 1_000_000.0) + " ms"
//                        + "\n Weighted objectives: " + ((afterObjective - afterModel) / 1_000_000.0) + " ms"
//                        + "\n After maximizing objectives: " + ((afterModelObjective - afterObjective) / 1_000_000.0) + " ms"
//                        + "\n After solve: " + ((afterSolve - afterModelObjective) / 1_000_000.0) + " ms"
//                        + "\n After shift extraction: " + ((afterShifts - afterSolve) / 1_000_000.0) + " ms"
//                        + "\n After coverageResult extraction: " + ((afterCoverage - afterShifts) / 1_000_000.0) + " ms");

        return new ScheduleResult(true, shifts, coverage, optimizationValues, null);
    }

    private LinearExpr buildWeightedObjective(
            ScheduleModel scheduleModel) {

        List<LinearArgument> terms = new ArrayList<>();

        for (CoverageVariable coverage :
                scheduleModel.coverageVariables()) {

            int weight =
                    coverage.requirement().objectiveWeight();

            terms.add(
                    LinearExpr.term(
                            coverage.rewarded(),
                            weight
                    )
            );
        }

        return LinearExpr.sum(
                terms.toArray(new LinearArgument[0])
        );
    }


    private Map<Integer, List<IntVar>> groupCoverageByPriority(ScheduleModel scheduleModel) {
        Map<Integer, List<IntVar>> byPriority = new HashMap<>();

        for (CoverageVariable coverageVariable : scheduleModel.coverageVariables()) {

            byPriority
                    .computeIfAbsent(
                            coverageVariable
                                    .requirement()
                                    .objectiveWeight(),
                            ignored -> new ArrayList<>()
                    )
                    .add(
                            coverageVariable.rewarded()
                    );
        }

        return byPriority;
    }

    // =================================================================
    // Result conversion
    // =================================================================

    private List<Shift> buildShifts(ScheduleConfig config, List<PossibleShift> possibleShifts, IntVar[] worked, CpSolver solver) {
        List<Shift> result = new ArrayList<>();

        for (int shiftIndex = 0; shiftIndex < possibleShifts.size(); shiftIndex++) {

            if (solver.value(worked[shiftIndex]) != 1) {
                continue;
            }

            PossibleShift possible = possibleShifts.get(shiftIndex);

            var employee = config.employees().get(possible.employeeIndex());

            result.add(
                    new Shift(
                            employee.id(),
                            Day.values()[possible.dayIndex()],
                            TimeSlots.slotToTime(
                                    possible.startSlot()
                            ),
                            TimeSlots.slotToTime(
                                    possible.endSlot()
                            )
                    )
            );
        }

        result.sort(
                Comparator
                        .comparingInt(
                                (Shift shift) ->
                                        shift.day().ordinal()
                        )
                        .thenComparingInt(
                                shift ->
                                        TimeSlots.timeToSlot(
                                                shift.start()
                                        )
                        )
                        .thenComparing(
                                Shift::employeeId
                        )
        );

        return result;
    }

    private Map<String, Integer> calculateOptimizationValues(
            ScheduleModel scheduleModel,
            CpSolver solver) {

        Map<String, Integer> values = new HashMap<>();

        for (CoverageVariable coverage :
                scheduleModel.coverageVariables()) {

            String name =
                    coverage.requirement().name();

            int rewarded =
                    (int) solver.value(coverage.rewarded());

            values.merge(
                    name,
                    rewarded,
                    Integer::sum
            );
        }

        return values;
    }

    private List<CoverageResult> calculateCoverageResults(ScheduleConfig config, List<Shift> shifts) {
        List<CoverageResult> results = new ArrayList<>();

        for (CoverageRule requirement : config.coverage()) {

            int startSlot = TimeSlots.timeToSlot(requirement.start());

            int endSlot = TimeSlots.timeToSlot(requirement.end());

            for (Day day : requirement.days()) {

                for (int slot = startSlot; slot < endSlot; slot++) {

                    int actual = 0;

                    for (Shift shift : shifts) {

                        if (shift.day() != day) {
                            continue;
                        }

                        int shiftStart = TimeSlots.timeToSlot(shift.start());

                        int shiftEnd = TimeSlots.timeToSlot(shift.end());

                        if (shiftStart <= slot && slot < shiftEnd) {
                            actual++;
                        }
                    }

                    results.add(
                            new CoverageResult(
                                    requirement.name(),
                                    day,
                                    TimeSlots.slotToTime(slot),
                                    requirement.minimum(),
                                    requirement.target(),
                                    actual
                            )
                    );
                }
            }
        }

        return results;
    }
}
