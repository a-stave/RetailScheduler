package astave.retailscheduler.serialization;

import astave.retailscheduler.scheduler.model.ScheduleConfig;
import astave.retailscheduler.scheduler.model.ScheduleResult;

public record SavedSchedule(
        ScheduleConfig config,
        ScheduleResult result
) {
}
