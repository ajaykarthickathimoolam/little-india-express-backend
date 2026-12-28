package com.littleindiaexpress.payment.application.port.in;

public record CodEligibilityResponse(boolean allowed, String reason, long maxOrderMinor) {
}
