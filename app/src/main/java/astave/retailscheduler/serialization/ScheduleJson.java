package astave.retailscheduler.serialization;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import astave.retailscheduler.scheduler.model.ScheduleConfig;
import astave.retailscheduler.scheduler.model.ScheduleResult;

public final class ScheduleJson {

    private final ObjectMapper mapper;

    public ScheduleJson() {
        mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
    }

    public String writeConfig(ScheduleConfig config) throws JsonProcessingException {
        return mapper.writeValueAsString(config);
    }

    public ScheduleConfig readConfig(String json)
            throws JsonProcessingException {
        return mapper.readValue(json, ScheduleConfig.class);
    }

    public String writeResult(ScheduleResult result)
            throws JsonProcessingException {
        return mapper.writeValueAsString(result);
    }

    public ScheduleResult readResult(String json)
            throws JsonProcessingException {
        return mapper.readValue(json, ScheduleResult.class);
    }

    public String writeSavedSchedule(SavedSchedule schedule)
            throws JsonProcessingException {
        return mapper.writeValueAsString(schedule);
    }

    public SavedSchedule readSavedSchedule(String json)
            throws JsonProcessingException {
        return mapper.readValue(json, SavedSchedule.class);
    }
}