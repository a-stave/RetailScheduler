package astave.retailscheduler.scheduler.model;


public enum Day {
    SUNDAY(0),
    MONDAY(1),
    TUESDAY(2),
    WEDNESDAY(3),
    THURSDAY(4),
    FRIDAY(5),
    SATURDAY(6);

    private final int index;

    Day(int index) {
        this.index = index;
    }

    public int index() {
        return index;
    }
}
