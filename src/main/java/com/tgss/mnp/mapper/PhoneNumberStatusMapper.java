package com.tgss.mnp.mapper;

import com.tgss.mnp.dto.PhoneNumberStatusResponse;
import com.tgss.mnp.model.MobileOperator;
import org.springframework.stereotype.Component;

@Component
public class PhoneNumberStatusMapper {

    public PhoneNumberStatusResponse toResponse(String phoneNumber, MobileOperator original,
            MobileOperator current, boolean hasPendingRequest) {
        return new PhoneNumberStatusResponse(
                phoneNumber,
                original.getOrganizationKey(),
                current.getOrganizationKey(),
                !original.isSameAs(current),
                hasPendingRequest);
    }
}
