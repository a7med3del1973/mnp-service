package com.tgss.mnp.exception;

import com.tgss.mnp.model.enums.PortingRequestStatus;

public class InvalidPortingRequestStateException extends BusinessRuleException {

    public InvalidPortingRequestStateException(Long id, PortingRequestStatus current) {
        super("Porting request " + id + " is already " + current
                + "; only PENDING requests can be accepted or rejected");
    }
}
