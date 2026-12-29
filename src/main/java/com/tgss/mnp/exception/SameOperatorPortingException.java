package com.tgss.mnp.exception;

public class SameOperatorPortingException extends BusinessRuleException {

    public SameOperatorPortingException(String phoneNumber, String organizationKey) {
        super("Phone number " + phoneNumber + " is already held by " + organizationKey);
    }
}
