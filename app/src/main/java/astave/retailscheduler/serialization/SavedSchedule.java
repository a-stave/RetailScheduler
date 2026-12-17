package astave.retailscheduler.serialization;

import com.stave.scheduler.model.ScheduleConfig;
import com.stave.scheduler.model.ScheduleResult;

public record SavedSchedule(
        ScheduleConfig config,
        ScheduleResult result
) {
}
