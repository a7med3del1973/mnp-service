package com.tgss.mnp.dto;

public record PhoneNumberStatusResponse(
        String phoneNumber,
        String originalOperator,
        String currentOperator,
        boolean ported,
        boolean hasPendingRequest) {
}
