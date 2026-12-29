package com.tgss.mnp.exception;

public class MissingOrganizationHeaderException extends RuntimeException {

    public MissingOrganizationHeaderException() {
        super("The organization header is required");
    }
}
