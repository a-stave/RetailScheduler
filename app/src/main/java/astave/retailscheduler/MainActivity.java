package astave.retailscheduler;

import com.google.ortools.Loader;
import astave.retailscheduler.scheduler.model.Availability;
import astave.retailscheduler.scheduler.model.CoverageRule;
import astave.retailscheduler.scheduler.model.Day;
import astave.retailscheduler.scheduler.model.Employee;
import astave.retailscheduler.scheduler.model.ScheduleConfig;
import astave.retailscheduler.scheduler.model.ScheduleResult;
import astave.retailscheduler.scheduler.solver.ScheduleSolver;

import java.time.LocalTime;
import java.util.List;

public class MainActivity {

    public static void main(String[] args) {

        Loader.loadNativeLibraries();

        // -------------------------------------------------------------
        // Employees
        // -------------------------------------------------------------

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
                2
        );
        CoverageRule lunchCoverage = new CoverageRule(
                "Lunch",
                List.of(Day.SUNDAY, Day.MONDAY, Day.TUESDAY, Day.WEDNESDAY, Day.THURSDAY, Day.FRIDAY, Day.SATURDAY),
                LocalTime.of(10, 0),
                LocalTime.of(14, 0),
                2,
                3,
                3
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
                8
        );
        CoverageRule orderCoverage = new CoverageRule(
                "Ordering",
                List.of(Day.MONDAY, Day.WEDNESDAY, Day.FRIDAY),
                LocalTime.of(8, 0),
                LocalTime.of(13, 0),
                2,
                4,
                10
        );
        CoverageRule fridayCoverage = new CoverageRule(
                "Friday",
                List.of(Day.FRIDAY),
                LocalTime.of(8, 0),
                LocalTime.of(18, 0),
                3,
                4,
                4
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

        // -------------------------------------------------------------
        // Solve
        // -------------------------------------------------------------

        ScheduleSolver solver =
                new ScheduleSolver();

        ScheduleResult result =
                solver.solve(config);

        // -------------------------------------------------------------
        // Print result
        // -------------------------------------------------------------

        System.out.println();
        System.out.println("================================");
        System.out.println("       SCHEDULE RESULT");
        System.out.println("================================");

        System.out.println(
                "Feasible: " + result.feasible()
        );

        if (result.error() != null) {
            System.out.println(
                    "Error: " + result.error()
            );
            return;
        }

        System.out.println(
                "Total hours: " + result.totalHours()
        );

        System.out.println();

        System.out.println("Shifts:");
        System.out.println("--------------------------------");

        for (var shift : result.shifts()) {
            System.out.printf(
                    "%-8s %-10s %s - %s (%.1f hours)%n",
                    shift.employeeId(),
                    shift.day(),
                    shift.start(),
                    shift.end(),
                    shift.hours()
            );
        }

        System.out.println();

        System.out.println("Coverage:");
        System.out.println("--------------------------------");

        for (var coverage : result.coverage()) {

            System.out.printf(
                    "%-10s %-9s %s  min=%d  target=%d  actual=%d%n",
                    coverage.name(),
                    coverage.day(),
                    coverage.time(),
                    coverage.minimum(),
                    coverage.target(),
                    coverage.actual()
            );
        }

        System.out.println();

        System.out.println("Optimization values:");
        System.out.println("--------------------------------");

        result.optimizationValues()
                .forEach(
                        (name, value) ->
                                System.out.println(
                                        name
                                                + ": "
                                                + value
                                )
                );
    }
}
