package com.tgss.mnp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record SubmitPortingRequest(
        @NotBlank
        @Pattern(regexp = SubmitPortingRequest.PHONE_NUMBER_PATTERN,
                message = SubmitPortingRequest.PHONE_NUMBER_MESSAGE)
        String phoneNumber) {

    public static final String PHONE_NUMBER_PATTERN = "01\\d{9}";
    public static final String PHONE_NUMBER_MESSAGE = "must be 11 digits starting with 01";
}
