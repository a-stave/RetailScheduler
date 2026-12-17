package astave.retailscheduler.scheduler.solver;

import com.google.ortools.sat.IntVar;
import com.stave.scheduler.model.CoverageRule;

public record CoverageVariable(CoverageRule requirement, int dayIndex, int slot, IntVar rewarded) {
}
