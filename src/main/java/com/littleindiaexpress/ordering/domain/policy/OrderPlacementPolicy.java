package com.littleindiaexpress.ordering.domain.policy;

import com.littleindiaexpress.ordering.domain.exception.InvalidOrderStateException;
import com.littleindiaexpress.ordering.domain.model.OrderLine;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class OrderPlacementPolicy {

    public void assertPlaceable(List<OrderLine> lines) {
        if (lines.isEmpty()) {
            throw new InvalidOrderStateException("An order needs at least one line");
        }
        Set<UUID> variants = new HashSet<>();
        for (OrderLine line : lines) {
            if (line.quantity() <= 0) {
                throw new InvalidOrderStateException("Line quantity must be positive");
            }
            if (line.unitPrice().amountMinor() <= 0) {
                throw new InvalidOrderStateException("Line price must be positive");
            }
            if (!variants.add(line.variantId())) {
                throw new InvalidOrderStateException("Each pack size can appear on only one line");
            }
        }
    }
}
