package com.littleindiaexpress.shared.kernel.domain;

public record Money(long amountMinor, String currency) {

    public static final String USD = "USD";

    public Money {
        if (amountMinor < 0) {
            throw new IllegalArgumentException("Money amount cannot be negative");
        }
        if (!USD.equals(currency)) {
            throw new IllegalArgumentException("Currency must be USD");
        }
    }

    public static Money usd(long amountMinor) {
        return new Money(amountMinor, USD);
    }

    public static Money zero() {
        return usd(0);
    }

    public Money plus(Money other) {
        requireSameCurrency(other);
        return new Money(Math.addExact(amountMinor, other.amountMinor), currency);
    }

    public Money times(int quantity) {
        return new Money(Math.multiplyExact(amountMinor, quantity), currency);
    }

    private void requireSameCurrency(Money other) {
        if (!currency.equals(other.currency)) {
            throw new IllegalArgumentException("Cannot add " + other.currency + " to " + currency);
        }
    }
}
