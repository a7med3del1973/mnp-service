package com.tgss.mnp.controller;

import com.tgss.mnp.controller.support.CurrentOperator;
import com.tgss.mnp.dto.PhoneNumberStatusResponse;
import com.tgss.mnp.dto.SubmitPortingRequest;
import com.tgss.mnp.model.MobileOperator;
import com.tgss.mnp.service.PhoneNumberService;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/phone-numbers")
@RequiredArgsConstructor
public class PhoneNumberController {

    private final PhoneNumberService service;

    @GetMapping("/{phoneNumber}/status")
    public PhoneNumberStatusResponse getStatus(@CurrentOperator MobileOperator caller,
            @PathVariable
            @Pattern(regexp = SubmitPortingRequest.PHONE_NUMBER_PATTERN,
                    message = SubmitPortingRequest.PHONE_NUMBER_MESSAGE)
            String phoneNumber) {
        return service.getStatus(phoneNumber);
    }
}
