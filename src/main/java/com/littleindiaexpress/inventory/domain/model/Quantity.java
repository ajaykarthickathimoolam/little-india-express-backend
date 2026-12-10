package com.littleindiaexpress.inventory.domain.model;

public record Quantity(int value) {

    public Quantity {
        if (value < 0) {
            throw new IllegalArgumentException("Quantity cannot be negative");
        }
    }

    public static Quantity of(int value) {
        return new Quantity(value);
    }

    public static Quantity zero() {
        return new Quantity(0);
    }

    public boolean isPositive() {
        return value > 0;
    }

    public boolean isLessThan(Quantity other) {
        return value < other.value;
    }

    public Quantity plus(Quantity other) {
        return new Quantity(value + other.value);
    }

    public Quantity minus(Quantity other) {
        return new Quantity(value - other.value);
    }
}
