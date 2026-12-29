package com.tgss.mnp.dto;

import com.tgss.mnp.model.enums.PortingRequestStatus;
import java.time.Instant;

public record PortingRequestResponse(
        Long id,
        String phoneNumber,
        String recipientOrganizationKey,
        String donorOrganizationKey,
        PortingRequestStatus status,
        Instant requestedAt,
        Instant resolvedAt) {
}
