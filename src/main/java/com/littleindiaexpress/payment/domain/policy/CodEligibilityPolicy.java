package com.littleindiaexpress.payment.domain.policy;

import com.littleindiaexpress.payment.domain.exception.CodNotAllowedException;
import com.littleindiaexpress.payment.domain.model.CodPolicy;
import com.littleindiaexpress.shared.kernel.domain.Money;

public class CodEligibilityPolicy {

    public void assertEligible(CodPolicy policy, Money orderTotal, String region) {
        if (policy == null || !policy.active()) {
            throw new CodNotAllowedException("Cash on delivery is not available right now");
        }
        if (!policy.currency().equals(orderTotal.currency())) {
            throw new CodNotAllowedException("Cash on delivery is only available in " + policy.currency());
        }
        if (orderTotal.amountMinor() > policy.maxOrderMinor()) {
            throw new CodNotAllowedException(
                    "Cash on delivery is only available for orders up to "
                            + format(policy.maxOrderMinor(), policy.currency()));
        }
        if (!policy.allowsRegion(region)) {
            throw new CodNotAllowedException("Cash on delivery is not available for " + region);
        }
    }

    public boolean isEligible(CodPolicy policy, Money orderTotal, String region) {
        try {
            assertEligible(policy, orderTotal, region);
            return true;
        } catch (CodNotAllowedException exception) {
            return false;
        }
    }

    public String denialReason(CodPolicy policy, Money orderTotal, String region) {
        try {
            assertEligible(policy, orderTotal, region);
            return null;
        } catch (CodNotAllowedException exception) {
            return exception.getMessage();
        }
    }

    private static String format(long amountMinor, String currency) {
        long dollars = amountMinor / 100;
        long cents = amountMinor % 100;
        return currency.equals("USD")
                ? String.format("$%d.%02d", dollars, cents)
                : amountMinor + " " + currency;
    }
}
