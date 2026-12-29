package com.tgss.mnp.exception;

public class OperatorNotAllowedException extends BusinessRuleException {

    public OperatorNotAllowedException(Long requestId, String organizationKey) {
        super("Operator " + organizationKey + " is not the donor of porting request " + requestId);
    }
}
