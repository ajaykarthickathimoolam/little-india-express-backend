package com.littleindiaexpress.payment.application.port.in;

public interface CheckCodEligibilityUseCase {

    CodEligibilityResponse check(long amountMinor, String region);
}
