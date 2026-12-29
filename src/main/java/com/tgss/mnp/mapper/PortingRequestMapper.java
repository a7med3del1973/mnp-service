package com.tgss.mnp.mapper;

import com.tgss.mnp.dto.PortingRequestResponse;
import com.tgss.mnp.model.PortingRequest;
import org.springframework.stereotype.Component;

@Component
public class PortingRequestMapper {

    public PortingRequestResponse toResponse(PortingRequest request) {
        return new PortingRequestResponse(
                request.getId(),
                request.getPhoneNumber(),
                request.getRecipientOperator().getOrganizationKey(),
                request.getDonorOperator().getOrganizationKey(),
                request.getStatus(),
                request.getRequestedAt(),
                request.getResolvedAt());
    }
}
