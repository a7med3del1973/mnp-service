package com.tgss.mnp.exception;

public class UnknownOrganizationException extends RuntimeException {

    public UnknownOrganizationException() {
        super("The organization header does not match any operator");
    }
}
