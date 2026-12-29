package com.tgss.mnp.service;

import com.tgss.mnp.dto.PhoneNumberStatusResponse;
import com.tgss.mnp.model.MobileOperator;

public interface PhoneNumberService {

    MobileOperator resolveCurrentHolder(String phoneNumber);

    PhoneNumberStatusResponse getStatus(String phoneNumber);
}
