package com.littleindiaexpress.payment.application.dto;

public record CodEligibilityResponse(boolean allowed, String reason, long maxOrderMinor) {
}
