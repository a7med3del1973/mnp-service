package com.tgss.mnp.dto;

import com.tgss.mnp.validation.PhoneNumber;
import jakarta.validation.constraints.NotBlank;

public record SubmitPortingRequest(
        @NotBlank
        @PhoneNumber
        String phoneNumber) {
}
