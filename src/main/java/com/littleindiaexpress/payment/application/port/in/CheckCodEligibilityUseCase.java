package com.littleindiaexpress.payment.application.port.in;

import com.littleindiaexpress.payment.application.dto.CodEligibilityResponse;

public interface CheckCodEligibilityUseCase {

    CodEligibilityResponse check(long amountMinor, String region);
}
