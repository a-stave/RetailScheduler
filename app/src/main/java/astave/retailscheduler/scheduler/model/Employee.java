package astave.retailscheduler.scheduler.model;


import java.util.List;

public record Employee(String id, String name, List<Availability> availability, double maxHoursPerWeek) {
    public Employee {
        id = normalizeId(id);
        name = normalizeName(name);

        if (availability == null) {
            availability = List.of();
        } else {
            availability = List.copyOf(availability); // Makes record's list immutable
        }

        if (maxHoursPerWeek < 0) {
            throw new IllegalArgumentException("Maximum Hours per Week cannot be negative");
        }
    }

    public Employee(String id, String name) {
        this(id, name, List.of(), 20.0);
    }

    private static String normalizeId(String value) {
        if (value == null) {
            throw new IllegalArgumentException("ID cannot be null");
        }

        value = value.trim().toLowerCase();

        if (value.isEmpty()) {
            throw new IllegalArgumentException("ID cannot be empty");
        }
        return value;
    }

    private static String normalizeName(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Name cannot be null");
        }

        value = value.trim();

        if (value.isEmpty()) {
            throw new IllegalArgumentException("Name cannot be empty");
        }

        return value;
    }
}
