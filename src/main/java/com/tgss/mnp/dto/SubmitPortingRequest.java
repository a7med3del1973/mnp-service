package com.tgss.mnp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record SubmitPortingRequest(
        @NotBlank
        @Pattern(regexp = "01\\d{9}", message = "must be 11 digits starting with 01")
        String phoneNumber) {
}
