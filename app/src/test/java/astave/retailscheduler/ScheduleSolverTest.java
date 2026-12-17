package astave.retailscheduler;

import com.google.ortools.Loader;
import astave.retailscheduler.scheduler.model.*;
import astave.retailscheduler.scheduler.solver.ScheduleSolver;

import astave.retailscheduler.serialization.SavedSchedule;
import astave.retailscheduler.serialization.ScheduleJson;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ScheduleSolverTest {

    @BeforeAll
    static void loadOrTools() {
        Loader.loadNativeLibraries();
    }

    @Test
    void generatesFeasibleScheduleThatMeetsCoverageTargets() {

        Employee alice = new Employee(
                "alice",
                "Alice",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(8, 0),
                                LocalTime.of(17, 0)
                        )
                ),
                8.0
        );

        Employee bob = new Employee(
                "bob",
                "Bob",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(8, 0),
                                LocalTime.of(17, 0)
                        )
                ),
                8.0
        );

        CoverageRule coverage = new CoverageRule(
                "Lunch",
                List.of(Day.MONDAY),
                LocalTime.of(10, 0),
                LocalTime.of(14, 0),
                1,
                2,
                1
        );

        ScheduleConfig config = new ScheduleConfig(
                LocalTime.of(8, 0),
                LocalTime.of(17, 0),
                4.0,
                8.0,
                12.0,
                16.0,
                List.of(alice, bob),
                List.of(coverage)
        );

        ScheduleResult result =
                new ScheduleSolver().solve(config);

        assertTrue(result.feasible());
        assertNull(result.error());

        assertFalse(result.shifts().isEmpty());
        assertFalse(result.coverage().isEmpty());

        assertTrue(
                result.minimumCoverageViolations().isEmpty()
        );

        assertTrue(
                result.belowTarget().isEmpty()
        );
    }

    @Test
    void doesNotScheduleEmployeeOutsideAvailability() {

        Employee alice = new Employee(
                "alice",
                "Alice",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(12, 0),
                                LocalTime.of(17, 0)
                        )
                ),
                8.0
        );

        CoverageRule coverage = new CoverageRule(
                "Morning",
                List.of(Day.MONDAY),
                LocalTime.of(9, 0),
                LocalTime.of(11, 0),
                1,
                1,
                1
        );

        ScheduleConfig config = new ScheduleConfig(
                LocalTime.of(8, 0),
                LocalTime.of(17, 0),
                2.0,
                8.0,
                12.0,
                8.0,
                List.of(alice),
                List.of(coverage)
        );

        ScheduleResult result =
                new ScheduleSolver().solve(config);

        assertFalse(result.feasible());

        assertEquals(
                "No feasible schedule exists under the current "
                        + "hard constraints. Check minimum coverage, "
                        + "availability, budget, and rest rules.",
                result.error()
        );
    }

    @Test
    void generatedShiftsRespectMinimumAndMaximumShiftLength() {

        Employee alice = new Employee(
                "alice",
                "Alice",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(8, 0),
                                LocalTime.of(17, 0)
                        )
                ),
                8.0
        );

        CoverageRule coverage = new CoverageRule(
                "Lunch",
                List.of(Day.MONDAY),
                LocalTime.of(10, 0),
                LocalTime.of(14, 0),
                1,
                1,
                1
        );

        ScheduleConfig config = new ScheduleConfig(
                LocalTime.of(8, 0),
                LocalTime.of(17, 0),
                4.0,
                6.0,
                12.0,
                8.0,
                List.of(alice),
                List.of(coverage)
        );

        ScheduleResult result =
                new ScheduleSolver().solve(config);

        assertTrue(result.feasible());
        assertEquals(1, result.shifts().size());

        Shift shift = result.shifts().getFirst();

        assertTrue(
                shift.hours() >= 4.0,
                "Shift is shorter than minimum length"
        );

        assertTrue(
                shift.hours() <= 6.0,
                "Shift exceeds maximum length"
        );

        // Since the target is already met with one shift,
        // there is no reason for the optimizer to make it longer.
        assertEquals(4.0, shift.hours(), 0.001);
    }

    @Test
    void employeeCannotExceedWeeklyHourLimit() {

        Employee alice = new Employee(
                "alice",
                "Alice",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(8, 0),
                                LocalTime.of(17, 0)
                        ),
                        new Availability(
                                Day.TUESDAY,
                                LocalTime.of(8, 0),
                                LocalTime.of(17, 0)
                        )
                ),
                4.0
        );

        CoverageRule monday = new CoverageRule(
                "Monday",
                List.of(Day.MONDAY),
                LocalTime.of(10, 0),
                LocalTime.of(14, 0),
                1,
                1,
                1
        );

        CoverageRule tuesday = new CoverageRule(
                "Tuesday",
                List.of(Day.TUESDAY),
                LocalTime.of(10, 0),
                LocalTime.of(14, 0),
                1,
                1,
                1
        );

        ScheduleConfig config = new ScheduleConfig(
                LocalTime.of(8, 0),
                LocalTime.of(17, 0),
                4.0,
                8.0,
                12.0,
                8.0,
                List.of(alice),
                List.of(monday, tuesday)
        );

        ScheduleResult result =
                new ScheduleSolver().solve(config);

        assertFalse(result.feasible());

        assertEquals(
                "No feasible schedule exists under the current "
                        + "hard constraints. Check minimum coverage, "
                        + "availability, budget, and rest rules.",
                result.error()
        );
    }

    @Test
    void scheduleCannotExceedWeeklyBudget() {

        Employee alice = new Employee(
                "alice",
                "Alice",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(8, 0),
                                LocalTime.of(17, 0)
                        )
                ),
                8.0
        );

        CoverageRule coverage = new CoverageRule(
                "Lunch",
                List.of(Day.MONDAY),
                LocalTime.of(10, 0),
                LocalTime.of(14, 0),
                1,
                1,
                1
        );

        ScheduleConfig config = new ScheduleConfig(
                LocalTime.of(8, 0),
                LocalTime.of(17, 0),
                4.0,
                8.0,
                12.0,
                2.0,
                List.of(alice),
                List.of(coverage)
        );

        ScheduleResult result =
                new ScheduleSolver().solve(config);

        assertFalse(result.feasible());

        assertEquals(
                "No feasible schedule exists under the current "
                        + "hard constraints. Check minimum coverage, "
                        + "availability, budget, and rest rules.",
                result.error()
        );
    }

    @Test
    void employeeShiftsDoNotOverlap() {

        Employee alice = new Employee(
                "alice",
                "Alice",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(8, 0),
                                LocalTime.of(18, 0)
                        )
                ),
                8.0
        );

        Employee bob = new Employee(
                "bob",
                "Bob",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(8, 0),
                                LocalTime.of(18, 0)
                        )
                ),
                8.0
        );

        CoverageRule coverage = new CoverageRule(
                "Lunch",
                List.of(Day.MONDAY),
                LocalTime.of(10, 0),
                LocalTime.of(14, 0),
                1,
                1,
                1
        );

        ScheduleConfig config = new ScheduleConfig(
                LocalTime.of(8, 0),
                LocalTime.of(18, 0),
                2.0,
                6.0,
                12.0,
                8.0,
                List.of(alice, bob),
                List.of(coverage)
        );

        ScheduleResult result =
                new ScheduleSolver().solve(config);

        assertTrue(
                result.feasible(),
                () -> "Expected feasible schedule, but got: "
                        + result.error()
        );

        // Every pair of shifts belonging to the same employee
        // must be non-overlapping.
        List<Shift> shifts = result.shifts();

        for (int i = 0; i < shifts.size(); i++) {

            for (int j = i + 1; j < shifts.size(); j++) {

                Shift first = shifts.get(i);
                Shift second = shifts.get(j);

                if (!first.employeeId().equals(second.employeeId())) {
                    continue;
                }

                if (first.day() != second.day()) {
                    continue;
                }

                assertTrue(
                        !first.end().isAfter(second.start())
                                || !second.end().isAfter(first.start()),
                        () -> "Overlapping shifts found for "
                                + first.employeeId()
                                + ": "
                                + first.start()
                                + "-"
                                + first.end()
                                + " and "
                                + second.start()
                                + "-"
                                + second.end()
                );
            }
        }
    }

    @Test
    void employeeCannotWorkMoreThanFiveDaysPerWeek() {

        Employee alice = new Employee(
                "alice",
                "Alice",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(8, 0),
                                LocalTime.of(10, 0)
                        ),
                        new Availability(
                                Day.TUESDAY,
                                LocalTime.of(8, 0),
                                LocalTime.of(10, 0)
                        ),
                        new Availability(
                                Day.WEDNESDAY,
                                LocalTime.of(8, 0),
                                LocalTime.of(10, 0)
                        ),
                        new Availability(
                                Day.THURSDAY,
                                LocalTime.of(8, 0),
                                LocalTime.of(10, 0)
                        ),
                        new Availability(
                                Day.FRIDAY,
                                LocalTime.of(8, 0),
                                LocalTime.of(10, 0)
                        ),
                        new Availability(
                                Day.SATURDAY,
                                LocalTime.of(8, 0),
                                LocalTime.of(10, 0)
                        )
                ),
                12.0
        );

        List<CoverageRule> coverage = List.of(
                new CoverageRule(
                        "Daily",
                        List.of(
                                Day.MONDAY,
                                Day.TUESDAY,
                                Day.WEDNESDAY,
                                Day.THURSDAY,
                                Day.FRIDAY,
                                Day.SATURDAY
                        ),
                        LocalTime.of(8, 0),
                        LocalTime.of(10, 0),
                        1,
                        1,
                        1
                )
        );

        ScheduleConfig config = new ScheduleConfig(
                LocalTime.of(8, 0),
                LocalTime.of(10, 0),
                2.0,
                2.0,
                0.0,
                12.0,
                List.of(alice),
                coverage
        );

        ScheduleResult result =
                new ScheduleSolver().solve(config);

        assertFalse(result.feasible());

        assertEquals(
                "No feasible schedule exists under the current "
                        + "hard constraints. Check minimum coverage, "
                        + "availability, budget, and rest rules.",
                result.error()
        );
    }

    @Test
    void employeeCanWorkFiveDaysPerWeek() {

        Employee alice = new Employee(
                "alice",
                "Alice",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(8, 0),
                                LocalTime.of(10, 0)
                        ),
                        new Availability(
                                Day.TUESDAY,
                                LocalTime.of(8, 0),
                                LocalTime.of(10, 0)
                        ),
                        new Availability(
                                Day.WEDNESDAY,
                                LocalTime.of(8, 0),
                                LocalTime.of(10, 0)
                        ),
                        new Availability(
                                Day.THURSDAY,
                                LocalTime.of(8, 0),
                                LocalTime.of(10, 0)
                        ),
                        new Availability(
                                Day.FRIDAY,
                                LocalTime.of(8, 0),
                                LocalTime.of(10, 0)
                        ),
                        new Availability(
                                Day.SATURDAY,
                                LocalTime.of(8, 0),
                                LocalTime.of(10, 0)
                        )
                ),
                10.0
        );

        List<CoverageRule> coverage = List.of(
                new CoverageRule(
                        "Daily",
                        List.of(
                                Day.MONDAY,
                                Day.TUESDAY,
                                Day.WEDNESDAY,
                                Day.THURSDAY,
                                Day.FRIDAY
                        ),
                        LocalTime.of(8, 0),
                        LocalTime.of(10, 0),
                        1,
                        1,
                        1
                )
        );

        ScheduleConfig config = new ScheduleConfig(
                LocalTime.of(8, 0),
                LocalTime.of(10, 0),
                2.0,
                2.0,
                0.0,
                10.0,
                List.of(alice),
                coverage
        );

        ScheduleResult result =
                new ScheduleSolver().solve(config);

        assertTrue(
                result.feasible(),
                () -> "Expected feasible schedule, but got: "
                        + result.error()
        );

        assertEquals(5, result.shifts().size());

        assertEquals(
                10.0,
                result.totalHours(),
                0.001
        );
    }

    @Test
    void employeeCannotBeScheduledOutsideAvailability() {

        Employee alice = new Employee(
                "alice",
                "Alice",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(10, 0),
                                LocalTime.of(14, 0)
                        )
                ),
                8.0
        );

        CoverageRule coverage = new CoverageRule(
                "Morning",
                List.of(Day.MONDAY),
                LocalTime.of(8, 0),
                LocalTime.of(10, 0),
                1,
                1,
                1
        );

        ScheduleConfig config = new ScheduleConfig(
                LocalTime.of(8, 0),
                LocalTime.of(18, 0),
                2.0,
                4.0,
                0.0,
                8.0,
                List.of(alice),
                List.of(coverage)
        );

        ScheduleResult result =
                new ScheduleSolver().solve(config);

        assertFalse(result.feasible());
    }

    @Test
    void shiftCanEndExactlyAtAvailabilityEnd() {

        Employee alice = new Employee(
                "alice",
                "Alice",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(10, 0),
                                LocalTime.of(14, 0)
                        )
                ),
                8.0
        );

        CoverageRule coverage = new CoverageRule(
                "Afternoon",
                List.of(Day.MONDAY),
                LocalTime.of(12, 0),
                LocalTime.of(14, 0),
                1,
                1,
                1
        );

        ScheduleConfig config = new ScheduleConfig(
                LocalTime.of(10, 0),
                LocalTime.of(14, 0),
                2.0,
                4.0,
                0.0,
                8.0,
                List.of(alice),
                List.of(coverage)
        );

        ScheduleResult result =
                new ScheduleSolver().solve(config);

        assertTrue(
                result.feasible(),
                () -> "Expected feasible schedule, but got: "
                        + result.error()
        );

        assertEquals(1, result.shifts().size());

        Shift shift = result.shifts().get(0);

        assertEquals(LocalTime.of(12, 0), shift.start());
        assertEquals(LocalTime.of(14, 0), shift.end());
    }

    @Test
    void scheduledShiftsDoNotExtendPastBusinessClose() {

        Employee alice = new Employee(
                "alice",
                "Alice",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(8, 0),
                                LocalTime.of(20, 0)
                        )
                ),
                8.0
        );

        CoverageRule coverage = new CoverageRule(
                "Afternoon",
                List.of(Day.MONDAY),
                LocalTime.of(16, 0),
                LocalTime.of(18, 0),
                1,
                1,
                1
        );

        ScheduleConfig config = new ScheduleConfig(
                LocalTime.of(8, 0),
                LocalTime.of(18, 0),
                2.0,
                4.0,
                0.0,
                8.0,
                List.of(alice),
                List.of(coverage)
        );

        ScheduleResult result =
                new ScheduleSolver().solve(config);

        assertTrue(
                result.feasible(),
                () -> "Expected feasible schedule, but got: "
                        + result.error()
        );

        assertEquals(1, result.shifts().size());

        Shift shift = result.shifts().get(0);

        assertTrue(
                !shift.end().isAfter(config.businessClose()),
                "Shift extends past business close"
        );
    }


    @Test
    void generatedShiftRespectsMinimumAndMaximumLength() {

        Employee alice = new Employee(
                "alice",
                "Alice",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(8, 0),
                                LocalTime.of(18, 0)
                        )
                ),
                8.0
        );

        CoverageRule coverage = new CoverageRule(
                "Midday",
                List.of(Day.MONDAY),
                LocalTime.of(12, 0),
                LocalTime.of(15, 0),
                1,
                1,
                1
        );

        ScheduleConfig config = new ScheduleConfig(
                LocalTime.of(8, 0),
                LocalTime.of(18, 0),
                3.0,
                4.0,
                0.0,
                8.0,
                List.of(alice),
                List.of(coverage)
        );

        ScheduleResult result =
                new ScheduleSolver().solve(config);

        assertTrue(
                result.feasible(),
                () -> "Expected feasible schedule, but got: "
                        + result.error()
        );

        assertEquals(1, result.shifts().size());

        Shift shift = result.shifts().get(0);

        assertTrue(
                shift.hours() >= 3.0,
                "Shift is shorter than minimum length"
        );

        assertTrue(
                shift.hours() <= 4.0,
                "Shift exceeds maximum length"
        );
    }

    @Test
    void zeroMinimumRestAllowsAdjacentDayShifts() {

        Employee alice = new Employee(
                "alice",
                "Alice",
                List.of(
                        new Availability(
                                Day.SUNDAY,
                                LocalTime.of(18, 0),
                                LocalTime.of(22, 0)
                        ),
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(8, 0),
                                LocalTime.of(12, 0)
                        )
                ),
                8.0
        );

        CoverageRule sunday = new CoverageRule(
                "Sunday",
                List.of(Day.SUNDAY),
                LocalTime.of(18, 0),
                LocalTime.of(22, 0),
                1,
                1,
                1
        );

        CoverageRule monday = new CoverageRule(
                "Monday",
                List.of(Day.MONDAY),
                LocalTime.of(8, 0),
                LocalTime.of(12, 0),
                1,
                1,
                1
        );

        ScheduleConfig config = new ScheduleConfig(
                LocalTime.of(8, 0),
                LocalTime.of(22, 0),
                4.0,
                4.0,
                0.0,
                8.0,
                List.of(alice),
                List.of(sunday, monday)
        );

        ScheduleResult result =
                new ScheduleSolver().solve(config);

        assertTrue(
                result.feasible(),
                () -> "Expected feasible schedule, but got: "
                        + result.error()
        );

        assertEquals(2, result.shifts().size());
    }

    @Test
    void minimumCoverageIsRequired() {

        Employee alice = new Employee(
                "alice",
                "Alice",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(10, 0),
                                LocalTime.of(12, 0)
                        )
                ),
                8.0
        );

        CoverageRule coverage = new CoverageRule(
                "Morning",
                List.of(Day.MONDAY),
                LocalTime.of(8, 0),
                LocalTime.of(10, 0),
                1,
                1,
                1
        );

        ScheduleConfig config = new ScheduleConfig(
                LocalTime.of(8, 0),
                LocalTime.of(12, 0),
                2.0,
                4.0,
                0.0,
                8.0,
                List.of(alice),
                List.of(coverage)
        );

        ScheduleResult result =
                new ScheduleSolver().solve(config);

        assertFalse(result.feasible());
    }

    @Test
    void targetCoverageDoesNotMakeScheduleInfeasible() {

        Employee alice = new Employee(
                "alice",
                "Alice",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(10, 0),
                                LocalTime.of(14, 0)
                        )
                ),
                4.0
        );

        CoverageRule coverage = new CoverageRule(
                "Morning",
                List.of(Day.MONDAY),
                LocalTime.of(10, 0),
                LocalTime.of(14, 0),
                1,
                2,
                1
        );

        ScheduleConfig config = new ScheduleConfig(
                LocalTime.of(10, 0),
                LocalTime.of(14, 0),
                4.0,
                4.0,
                0.0,
                4.0,
                List.of(alice),
                List.of(coverage)
        );

        ScheduleResult result =
                new ScheduleSolver().solve(config);

        assertTrue(
                result.feasible(),
                () -> "Expected feasible schedule, but got: "
                        + result.error()
        );

        assertEquals(1, result.shifts().size());

        assertTrue(
                result.coverage().stream()
                        .allMatch(CoverageResult::minimumMet)
        );

        assertTrue(
                result.coverage().stream()
                        .allMatch(coverageResult ->
                                !coverageResult.targetMet()
                        )
        );
    }

    @Test
    void optimizerImprovesCoverageTowardTarget() {

        Employee alice = new Employee(
                "alice",
                "Alice",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(10, 0),
                                LocalTime.of(14, 0)
                        )
                ),
                4.0
        );

        Employee bob = new Employee(
                "bob",
                "Bob",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(10, 0),
                                LocalTime.of(14, 0)
                        )
                ),
                4.0
        );

        CoverageRule coverage = new CoverageRule(
                "Morning",
                List.of(Day.MONDAY),
                LocalTime.of(10, 0),
                LocalTime.of(14, 0),
                1,
                2,
                1
        );

        ScheduleConfig config = new ScheduleConfig(
                LocalTime.of(10, 0),
                LocalTime.of(14, 0),
                4.0,
                4.0,
                0.0,
                8.0,
                List.of(alice, bob),
                List.of(coverage)
        );

        ScheduleResult result =
                new ScheduleSolver().solve(config);

        assertTrue(
                result.feasible(),
                () -> "Expected feasible schedule, but got: "
                        + result.error()
        );

        assertEquals(2, result.shifts().size());

        assertTrue(
                result.coverage().stream()
                        .allMatch(CoverageResult::targetMet)
        );
    }

    @Test
    void coverageResultReportsShortageCorrectly() {

        Employee alice = new Employee(
                "alice",
                "Alice",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(10, 0),
                                LocalTime.of(12, 0)
                        )
                ),
                2.0
        );

        CoverageRule coverage = new CoverageRule(
                "Morning",
                List.of(Day.MONDAY),
                LocalTime.of(10, 0),
                LocalTime.of(12, 0),
                2,
                3,
                1
        );

        ScheduleConfig config = new ScheduleConfig(
                LocalTime.of(10, 0),
                LocalTime.of(12, 0),
                2.0,
                2.0,
                0.0,
                2.0,
                List.of(alice),
                List.of(coverage)
        );

        ScheduleResult result =
                new ScheduleSolver().solve(config);

        assertFalse(result.feasible());
    }

    @Test
    void higherWeightedCoverageIsPreferred() {

        Employee alice = new Employee(
                "alice",
                "Alice",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(10, 0),
                                LocalTime.of(14, 0)
                        )
                ),
                2.0
        );

        CoverageRule highWeight = new CoverageRule(
                "High Weight",
                List.of(Day.MONDAY),
                LocalTime.of(10, 0),
                LocalTime.of(12, 0),
                0,
                1,
                100
        );

        CoverageRule lowWeight = new CoverageRule(
                "Low Weight",
                List.of(Day.MONDAY),
                LocalTime.of(12, 0),
                LocalTime.of(14, 0),
                0,
                1,
                1
        );

        ScheduleConfig config = new ScheduleConfig(
                LocalTime.of(10, 0),
                LocalTime.of(14, 0),
                2.0,
                2.0,
                0.0,
                2.0,
                List.of(alice),
                List.of(highWeight, lowWeight)
        );

        ScheduleResult result =
                new ScheduleSolver().solve(config);

        assertTrue(
                result.feasible(),
                () -> "Expected feasible schedule, but got: "
                        + result.error()
        );

        assertEquals(
                4,
                result.optimizationValues().get("High Weight")
        );

        assertEquals(
                0,
                result.optimizationValues().get("Low Weight")
        );
    }


    @Test
    void equalPriorityCoverageObjectivesAreOptimizedTogether() {

        Employee alice = new Employee(
                "alice",
                "Alice",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(10, 0),
                                LocalTime.of(14, 0)
                        )
                ),
                4.0
        );

        Employee bob = new Employee(
                "bob",
                "Bob",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(10, 0),
                                LocalTime.of(14, 0)
                        )
                ),
                4.0
        );

        CoverageRule first = new CoverageRule(
                "First",
                List.of(Day.MONDAY),
                LocalTime.of(10, 0),
                LocalTime.of(12, 0),
                0,
                1,
                1
        );

        CoverageRule second = new CoverageRule(
                "Second",
                List.of(Day.MONDAY),
                LocalTime.of(12, 0),
                LocalTime.of(14, 0),
                0,
                1,
                1
        );

        ScheduleConfig config = new ScheduleConfig(
                LocalTime.of(10, 0),
                LocalTime.of(14, 0),
                2.0,
                2.0,
                0.0,
                4.0,
                List.of(alice, bob),
                List.of(first, second)
        );

        ScheduleResult result =
                new ScheduleSolver().solve(config);

        assertTrue(
                result.feasible(),
                () -> "Expected feasible schedule, but got: "
                        + result.error()
        );

        assertEquals(
                4,
                result.optimizationValues().get("First")
        );

        assertEquals(
                4,
                result.optimizationValues().get("Second")
        );
    }

    @Test
    void optimizationValuesAreIncludedInResult() {

        Employee alice = new Employee(
                "alice",
                "Alice",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(10, 0),
                                LocalTime.of(14, 0)
                        )
                ),
                4.0
        );

        CoverageRule coverage = new CoverageRule(
                "Morning",
                List.of(Day.MONDAY),
                LocalTime.of(10, 0),
                LocalTime.of(14, 0),
                1,
                1,
                1
        );

        ScheduleConfig config = new ScheduleConfig(
                LocalTime.of(10, 0),
                LocalTime.of(14, 0),
                4.0,
                4.0,
                0.0,
                4.0,
                List.of(alice),
                List.of(coverage)
        );

        ScheduleResult result =
                new ScheduleSolver().solve(config);

        assertTrue(result.feasible());

        assertTrue(
                result.optimizationValues().containsKey("Morning")
        );

        assertEquals(
                8,
                result.optimizationValues().get("Morning")
        );
    }

    @Test
    void highPriorityRulesCanBeOutweighedByOverlappingLowPriorityRules() {
        Employee alice = new Employee(
                "alice",
                "Alice",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(4, 0),
                                LocalTime.of(12, 0)
                        )
                ),
                4.0
        );

        CoverageRule highPriorityRule = new CoverageRule(
                "High Priority Rule",
                List.of(Day.MONDAY),
                LocalTime.of(8, 0),
                LocalTime.of(12, 0),
                0,
                1,
                5
        );

        CoverageRule lowPriorityRule = new CoverageRule(
                "Low Priority Rule 1",
                List.of(Day.MONDAY),
                LocalTime.of(4, 0),
                LocalTime.of(8, 0),
                0,
                1,
                3
        );

        CoverageRule lowPriorityRule1 = new CoverageRule(
                "Low Priority Rule 2",
                List.of(Day.MONDAY),
                LocalTime.of(4, 0),
                LocalTime.of(8, 0),
                0,
                1,
                4
        );

        ScheduleConfig config = new ScheduleConfig(
                LocalTime.of(4, 0),
                LocalTime.of(12, 0),
                4.0,
                4.0,
                0.0,
                4.0,
                List.of(alice),
                List.of(highPriorityRule, lowPriorityRule, lowPriorityRule1)
        );

        ScheduleResult result =
                new ScheduleSolver().solve(config);

        assertTrue(
                result.feasible(),
                () -> "Expected feasible schedule, but got: "
                        + result.error()
        );

        assertTrue(
                result.optimizationValues().containsKey("Low Priority Rule 1")
        );

        assertEquals(
                0,
                result.optimizationValues().get("High Priority Rule")
        );

        assertEquals(
                8,
                result.optimizationValues().get("Low Priority Rule 1")
        );

        assertEquals(
                8,
                result.optimizationValues().get("Low Priority Rule 2")
        );
    }

    @Test
    void weeklyBudgetLimitsTotalScheduledHours() {

        Employee alice = new Employee(
                "alice",
                "Alice",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(10, 0),
                                LocalTime.of(14, 0)
                        )
                ),
                4.0
        );

        Employee bob = new Employee(
                "bob",
                "Bob",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(10, 0),
                                LocalTime.of(14, 0)
                        )
                ),
                4.0
        );

        CoverageRule coverage = new CoverageRule(
                "Morning",
                List.of(Day.MONDAY),
                LocalTime.of(10, 0),
                LocalTime.of(14, 0),
                1,
                2,
                1
        );

        ScheduleConfig config = new ScheduleConfig(
                LocalTime.of(10, 0),
                LocalTime.of(14, 0),
                4.0,
                4.0,
                0.0,
                4.0,
                List.of(alice, bob),
                List.of(coverage)
        );

        ScheduleResult result =
                new ScheduleSolver().solve(config);

        assertTrue(
                result.feasible(),
                () -> "Expected feasible schedule, but got: "
                        + result.error()
        );

        assertEquals(4.0, result.totalHours(), 0.001);

        assertTrue(
                result.coverage().stream()
                        .allMatch(CoverageResult::minimumMet)
        );
    }

    @Test
    void insufficientBudgetMakesMinimumCoverageInfeasible() {

        Employee alice = new Employee(
                "alice",
                "Alice",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(10, 0),
                                LocalTime.of(14, 0)
                        )
                ),
                4.0
        );

        Employee bob = new Employee(
                "bob",
                "Bob",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(10, 0),
                                LocalTime.of(14, 0)
                        )
                ),
                4.0
        );

        CoverageRule coverage = new CoverageRule(
                "Morning",
                List.of(Day.MONDAY),
                LocalTime.of(10, 0),
                LocalTime.of(14, 0),
                2,
                2,
                1
        );

        ScheduleConfig config = new ScheduleConfig(
                LocalTime.of(10, 0),
                LocalTime.of(14, 0),
                4.0,
                4.0,
                0.0,
                4.0,
                List.of(alice, bob),
                List.of(coverage)
        );

        ScheduleResult result =
                new ScheduleSolver().solve(config);

        assertFalse(result.feasible());

        assertNotNull(result.error());
    }

    @Test
    void employeeMaximumHoursAreEnforcedIndependently() {

        Employee alice = new Employee(
                "alice",
                "Alice",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(10, 0),
                                LocalTime.of(14, 0)
                        )
                ),
                2.0
        );

        CoverageRule coverage = new CoverageRule(
                "Morning",
                List.of(Day.MONDAY),
                LocalTime.of(10, 0),
                LocalTime.of(14, 0),
                0,
                1,
                1
        );

        ScheduleConfig config = new ScheduleConfig(
                LocalTime.of(10, 0),
                LocalTime.of(14, 0),
                2.0,
                4.0,
                0.0,
                8.0,
                List.of(alice),
                List.of(coverage)
        );

        ScheduleResult result =
                new ScheduleSolver().solve(config);

        assertTrue(
                result.feasible(),
                () -> "Expected feasible schedule, but got: "
                        + result.error()
        );

        assertEquals(2.0, result.totalHours(), 0.001);

        assertEquals(
                2.0,
                result.shifts()
                        .stream()
                        .mapToDouble(Shift::hours)
                        .sum(),
                0.001
        );
    }

    @Test
    void employeeAndWeeklyLimitsAreBothEnforced() {

        Employee alice = new Employee(
                "alice",
                "Alice",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(10, 0),
                                LocalTime.of(14, 0)
                        )
                ),
                4.0
        );

        Employee bob = new Employee(
                "bob",
                "Bob",
                List.of(
                        new Availability(
                                Day.MONDAY,
                                LocalTime.of(10, 0),
                                LocalTime.of(14, 0)
                        )
                ),
                4.0
        );

        CoverageRule coverage = new CoverageRule(
                "Morning",
                List.of(Day.MONDAY),
                LocalTime.of(10, 0),
                LocalTime.of(14, 0),
                1,
                2,
                1
        );

        ScheduleConfig config = new ScheduleConfig(
                LocalTime.of(10, 0),
                LocalTime.of(14, 0),
                2.0,
                4.0,
                0.0,
                6.0,
                List.of(alice, bob),
                List.of(coverage)
        );

        ScheduleResult result =
                new ScheduleSolver().solve(config);

        assertTrue(
                result.feasible(),
                () -> "Expected feasible schedule, but got: "
                        + result.error()
        );

        assertEquals(6.0, result.totalHours(), 0.001);

        assertTrue(
                result.shifts()
                        .stream()
                        .mapToDouble(Shift::hours)
                        .allMatch(hours -> hours <= 4.0)
        );
    }

    @Test
    void largeScalePerformanceTest() {
        Employee boss = new Employee(
                "boss",
                "Bossman",
                List.of(
                        new Availability(Day.SUNDAY, LocalTime.of(4,0), LocalTime.of(20,0)),
                        new Availability(Day.MONDAY, LocalTime.of(4,0), LocalTime.of(20,0)),
                        new Availability(Day.TUESDAY, LocalTime.of(4,0), LocalTime.of(20,0)),
                        new Availability(Day.WEDNESDAY, LocalTime.of(4,0), LocalTime.of(20,0)),
                        new Availability(Day.THURSDAY, LocalTime.of(4,0), LocalTime.of(20,0)),
                        new Availability(Day.FRIDAY, LocalTime.of(4,0), LocalTime.of(20,0)),
                        new Availability(Day.SATURDAY, LocalTime.of(4,0), LocalTime.of(20,0))
                ),
                40.0
        );
        Employee mainCloser = new Employee(
                "mainCloser",
                "Wally",
                List.of(
                        new Availability(Day.SUNDAY, LocalTime.of(12,0), LocalTime.of(21,0)),
                        new Availability(Day.MONDAY, LocalTime.of(12,0), LocalTime.of(21,0)),
                        new Availability(Day.TUESDAY, LocalTime.of(12,0), LocalTime.of(21,0)),
                        new Availability(Day.WEDNESDAY, LocalTime.of(12,0), LocalTime.of(21,0)),
                        new Availability(Day.THURSDAY, LocalTime.of(12,0), LocalTime.of(21,0)),
                        new Availability(Day.FRIDAY, LocalTime.of(12,0), LocalTime.of(21,0)),
                        new Availability(Day.SATURDAY, LocalTime.of(12,0), LocalTime.of(21,0))
                ),
                32.0
        );
        Employee mainOpener = new Employee(
                "mainOpener",
                "James",
                List.of(
                        new Availability(Day.SUNDAY, LocalTime.of(4,0), LocalTime.of(16,0)),
                        new Availability(Day.MONDAY, LocalTime.of(4,0), LocalTime.of(16,0)),
                        new Availability(Day.TUESDAY, LocalTime.of(4,0), LocalTime.of(16,0)),
                        new Availability(Day.WEDNESDAY, LocalTime.of(4,0), LocalTime.of(16,0)),
                        new Availability(Day.THURSDAY, LocalTime.of(4,0), LocalTime.of(16,0)),
                        new Availability(Day.FRIDAY, LocalTime.of(4,0), LocalTime.of(16,0)),
                        new Availability(Day.SATURDAY, LocalTime.of(4,0), LocalTime.of(16,0))
                ),
                30.0
        );
        Employee asstBoss = new Employee(
                "asstBoss",
                "Ames",
                List.of(
                        new Availability(Day.SUNDAY, LocalTime.of(4,0), LocalTime.of(20,0)),
                        new Availability(Day.MONDAY, LocalTime.of(4,0), LocalTime.of(20,0)),
                        new Availability(Day.TUESDAY, LocalTime.of(4,0), LocalTime.of(20,0)),
                        new Availability(Day.WEDNESDAY, LocalTime.of(4,0), LocalTime.of(20,0)),
                        new Availability(Day.THURSDAY, LocalTime.of(4,0), LocalTime.of(20,0)),
                        new Availability(Day.FRIDAY, LocalTime.of(4,0), LocalTime.of(20,0)),
                        new Availability(Day.SATURDAY, LocalTime.of(4,0), LocalTime.of(20,0))
                ),
                30.0
        );
        Employee asstBoss2 = new Employee(
                "asstBoss2",
                "Ashe",
                List.of(
                        new Availability(Day.MONDAY, LocalTime.of(10,0), LocalTime.of(21,0)),
                        new Availability(Day.TUESDAY, LocalTime.of(10,0), LocalTime.of(21,0)),
                        new Availability(Day.WEDNESDAY, LocalTime.of(10,0), LocalTime.of(21,0)),
                        new Availability(Day.THURSDAY, LocalTime.of(10,0), LocalTime.of(21,0)),
                        new Availability(Day.FRIDAY, LocalTime.of(10,0), LocalTime.of(21,0)),
                        new Availability(Day.SATURDAY, LocalTime.of(10,0), LocalTime.of(21,0))
                ),
                40.0
        );
        Employee generalWorker = new Employee(
                "generalWorker",
                "Man",
                List.of(
                        new Availability(Day.SUNDAY, LocalTime.of(8,0), LocalTime.of(21,0)),
                        new Availability(Day.MONDAY, LocalTime.of(8,0), LocalTime.of(21,0)),
                        new Availability(Day.TUESDAY, LocalTime.of(8,0), LocalTime.of(21,0)),
                        new Availability(Day.WEDNESDAY, LocalTime.of(8,0), LocalTime.of(21,0)),
                        new Availability(Day.THURSDAY, LocalTime.of(8,0), LocalTime.of(21,0)),
                        new Availability(Day.FRIDAY, LocalTime.of(8,0), LocalTime.of(21,0)),
                        new Availability(Day.SATURDAY, LocalTime.of(8,0), LocalTime.of(21,0))
                ),
                32.0
        );
        Employee closer2 = new Employee(
                "closer2",
                "Billbob",
                List.of(
                        new Availability(Day.SUNDAY, LocalTime.of(16,0), LocalTime.of(21,0)),
                        new Availability(Day.MONDAY, LocalTime.of(16,0), LocalTime.of(21,0)),
                        new Availability(Day.TUESDAY, LocalTime.of(16,0), LocalTime.of(21,0)),
                        new Availability(Day.WEDNESDAY, LocalTime.of(16,0), LocalTime.of(21,0)),
                        new Availability(Day.THURSDAY, LocalTime.of(16,0), LocalTime.of(21,0)),
                        new Availability(Day.FRIDAY, LocalTime.of(16,0), LocalTime.of(21,0)),
                        new Availability(Day.SATURDAY, LocalTime.of(16,0), LocalTime.of(21,0))
                ),
                32.0
        );
        Employee student = new Employee(
                "student",
                "Me",
                List.of(
                        new Availability(Day.SUNDAY, LocalTime.of(4,0), LocalTime.of(20,0)),
                        new Availability(Day.SATURDAY, LocalTime.of(4,0), LocalTime.of(20,0))
                ),
                16.0
        );
        Employee opener = new Employee(
                "opener",
                "Au",
                List.of(
                        new Availability(Day.SUNDAY, LocalTime.of(4,0), LocalTime.of(10,0)),
                        new Availability(Day.MONDAY, LocalTime.of(4,0), LocalTime.of(10,0)),
                        new Availability(Day.TUESDAY, LocalTime.of(4,0), LocalTime.of(10,0)),
                        new Availability(Day.WEDNESDAY, LocalTime.of(4,0), LocalTime.of(10,0)),
                        new Availability(Day.THURSDAY, LocalTime.of(4,0), LocalTime.of(10,0)),
                        new Availability(Day.FRIDAY, LocalTime.of(4,0), LocalTime.of(10,0)),
                        new Availability(Day.SATURDAY, LocalTime.of(4,0), LocalTime.of(10,0))
                ),
                32.0
        );
        Employee opener2 = new Employee(
                "opener2",
                "May",
                List.of(
                        new Availability(Day.SUNDAY, LocalTime.of(4,0), LocalTime.of(18,0)),
                        new Availability(Day.MONDAY, LocalTime.of(4,0), LocalTime.of(18,0)),
                        new Availability(Day.TUESDAY, LocalTime.of(4,0), LocalTime.of(18,0)),
                        new Availability(Day.WEDNESDAY, LocalTime.of(4,0), LocalTime.of(18,0)),
                        new Availability(Day.THURSDAY, LocalTime.of(4,0), LocalTime.of(18,0)),
                        new Availability(Day.FRIDAY, LocalTime.of(4,0), LocalTime.of(18,0)),
                        new Availability(Day.SATURDAY, LocalTime.of(4,0), LocalTime.of(18,0))
                ),
                35.0
        );
        CoverageRule baseCoverage = new CoverageRule(
                "Base",
                List.of(Day.SUNDAY, Day.MONDAY, Day.TUESDAY, Day.WEDNESDAY, Day.THURSDAY, Day.FRIDAY, Day.SATURDAY),
                LocalTime.of(4, 0),
                LocalTime.of(21, 0),
                1,
                1,
                1
        );
        CoverageRule lunchCoverage = new CoverageRule(
                "Lunch",
                List.of(Day.SUNDAY, Day.MONDAY, Day.TUESDAY, Day.WEDNESDAY, Day.THURSDAY, Day.FRIDAY, Day.SATURDAY),
                LocalTime.of(10, 0),
                LocalTime.of(14, 0),
                2,
                3,
                2
        );
        CoverageRule dinnerCoverage = new CoverageRule(
                "Dinner",
                List.of(Day.SUNDAY, Day.MONDAY, Day.TUESDAY, Day.WEDNESDAY, Day.THURSDAY, Day.FRIDAY, Day.SATURDAY),
                LocalTime.of(16, 0),
                LocalTime.of(18, 0),
                2,
                3,
                3
        );
        CoverageRule inventoryCoverage = new CoverageRule(
                "Inventory",
                List.of(Day.TUESDAY, Day.THURSDAY, Day.SATURDAY),
                LocalTime.of(7, 0),
                LocalTime.of(13, 0),
                2,
                4,
                4
        );
        CoverageRule orderCoverage = new CoverageRule(
                "Ordering",
                List.of(Day.MONDAY, Day.WEDNESDAY, Day.FRIDAY),
                LocalTime.of(8, 0),
                LocalTime.of(13, 0),
                2,
                4,
                4
        );
        CoverageRule fridayCoverage = new CoverageRule(
                "Friday",
                List.of(Day.FRIDAY),
                LocalTime.of(8, 0),
                LocalTime.of(18, 0),
                3,
                4,
                2
        );
        ScheduleConfig config = new ScheduleConfig(
                LocalTime.of(4, 0),
                LocalTime.of(21, 0),
                4.0,
                8.5,
                12.0,
                260.0,
                List.of(boss, mainCloser, mainOpener, asstBoss, student, closer2, generalWorker, opener2, opener, asstBoss2),
                List.of(baseCoverage, lunchCoverage, dinnerCoverage, inventoryCoverage, orderCoverage, fridayCoverage)
        );
        ScheduleResult result =
                new ScheduleSolver().solve(config);

        assertTrue(
                result.feasible(),
                () -> "Expected feasible schedule, but got: "
                        + result.error()
        );
    }

    @Test
    void availabilityCannotEndBeforeItStarts() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new Availability(
                        Day.MONDAY,
                        LocalTime.of(14, 0),
                        LocalTime.of(10, 0)
                )
        );
    }

    @Test
    void shiftCannotEndBeforeItStarts() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new Shift(
                        "alice",
                        Day.MONDAY,
                        LocalTime.of(14, 0),
                        LocalTime.of(10, 0)
                )
        );
    }

    @Test
    void coverageTargetCannotBeBelowMinimum() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new CoverageRule(
                        "Morning",
                        List.of(Day.MONDAY),
                        LocalTime.of(10, 0),
                        LocalTime.of(14, 0),
                        2,
                        1,
                        1
                )
        );
    }

    @Test
    void maximumShiftLengthCannotBeBelowMinimum() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new ScheduleConfig(
                        LocalTime.of(10, 0),
                        LocalTime.of(18, 0),
                        6.0,
                        4.0,
                        8.0,
                        40.0,
                        List.of(),
                        List.of()
                )
        );
    }

    @Test
    void scheduleConfigSurvivesJsonRoundTrip() throws Exception {

        ScheduleConfig original = new ScheduleConfig(
                LocalTime.of(8, 0),
                LocalTime.of(20, 0),
                4.0,
                8.0,
                12.0,
                40.0,
                List.of(
                        new Employee(
                                "alice",
                                "Alice",
                                List.of(
                                        new Availability(
                                                Day.MONDAY,
                                                LocalTime.of(8, 0),
                                                LocalTime.of(17, 0)
                                        )
                                ),
                                16.0
                        )
                ),
                List.of(
                        new CoverageRule(
                                "Morning",
                                List.of(Day.MONDAY),
                                LocalTime.of(10, 0),
                                LocalTime.of(14, 0),
                                1,
                                2,
                                5
                        )
                )
        );

        ScheduleJson json = new ScheduleJson();

        String serialized = json.writeConfig(original);
        ScheduleConfig restored = json.readConfig(serialized);

        assertEquals(original, restored);
    }

    @Test
    void scheduleResultSurvivesJsonRoundTrip() throws Exception {

        ScheduleResult original = new ScheduleResult(
                true,
                List.of(
                        new Shift(
                                "alice",
                                Day.MONDAY,
                                LocalTime.of(10, 0),
                                LocalTime.of(14, 0)
                        )
                ),
                List.of(
                        new CoverageResult(
                                "Morning",
                                Day.MONDAY,
                                LocalTime.of(10, 0),
                                1,
                                2,
                                1
                        )
                ),
                Map.of(
                        "Morning", 4
                ),
                null
        );

        ScheduleJson json = new ScheduleJson();

        String serialized = json.writeResult(original);
        ScheduleResult restored = json.readResult(serialized);

        assertEquals(original, restored);
    }

    @Test
    void failedScheduleResultSurvivesJsonRoundTrip() throws Exception {

        ScheduleResult original = new ScheduleResult(
                false,
                List.of(),
                List.of(),
                Map.of(),
                "No feasible schedule."
        );

        ScheduleJson json = new ScheduleJson();

        String serialized = json.writeResult(original);
        ScheduleResult restored = json.readResult(serialized);

        assertEquals(original, restored);
    }

    @Test
    void savedScheduleSurvivesJsonRoundTrip() throws Exception {

        ScheduleConfig originalConfig = new ScheduleConfig(
                LocalTime.of(8, 0),
                LocalTime.of(20, 0),
                4.0,
                8.0,
                12.0,
                40.0,
                List.of(
                        new Employee(
                                "alice",
                                "Alice",
                                List.of(
                                        new Availability(
                                                Day.MONDAY,
                                                LocalTime.of(8, 0),
                                                LocalTime.of(17, 0)
                                        )
                                ),
                                16.0
                        )
                ),
                List.of(
                        new CoverageRule(
                                "Morning",
                                List.of(Day.MONDAY),
                                LocalTime.of(10, 0),
                                LocalTime.of(14, 0),
                                1,
                                2,
                                5
                        )
                )
        );

        ScheduleResult originalResult = new ScheduleResult(
                true,
                List.of(
                        new Shift(
                                "alice",
                                Day.MONDAY,
                                LocalTime.of(10, 0),
                                LocalTime.of(14, 0)
                        )
                ),
                List.of(
                        new CoverageResult(
                                "Morning",
                                Day.MONDAY,
                                LocalTime.of(10, 0),
                                1,
                                2,
                                1
                        )
                ),
                Map.of(
                        "Morning", 4
                ),
                null
        );

        SavedSchedule original = new SavedSchedule(originalConfig, originalResult);

        ScheduleJson json = new ScheduleJson();

        String serialized = json.writeSavedSchedule(original);
        System.out.print(serialized);
        SavedSchedule restored = json.readSavedSchedule(serialized);

        assertEquals(original, restored);
    }

}
