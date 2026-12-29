package com.tgss.mnp.exception;

import com.tgss.mnp.model.enums.PortingRequestStatus;

public class InvalidPortingRequestStateException extends BusinessRuleException {

    public InvalidPortingRequestStateException(Long id, PortingRequestStatus current, PortingRequestStatus target) {
        super("Porting request " + id + " cannot change from " + current + " to " + target
                + "; only PENDING requests can change status");
    }
}
