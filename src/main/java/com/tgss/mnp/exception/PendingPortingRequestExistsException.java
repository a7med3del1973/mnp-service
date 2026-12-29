package com.tgss.mnp.exception;

public class PendingPortingRequestExistsException extends BusinessRuleException {

    public PendingPortingRequestExistsException(String phoneNumber) {
        super("Phone number " + phoneNumber + " already has a pending porting request");
    }
}
