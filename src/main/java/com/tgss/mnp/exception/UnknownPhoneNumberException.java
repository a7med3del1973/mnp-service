package com.tgss.mnp.exception;

public class UnknownPhoneNumberException extends ResourceNotFoundException {

    public UnknownPhoneNumberException(String phoneNumber) {
        super("Phone number " + phoneNumber + " does not belong to any operator");
    }
}
