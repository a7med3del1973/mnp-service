package com.tgss.mnp.exception;

public class PortingRequestNotFoundException extends ResourceNotFoundException {

    public PortingRequestNotFoundException(Long id) {
        super("Porting request " + id + " not found");
    }
}
