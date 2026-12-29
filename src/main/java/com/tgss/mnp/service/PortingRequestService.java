package com.tgss.mnp.service;

import com.tgss.mnp.dto.PortingRequestResponse;
import com.tgss.mnp.dto.SubmitPortingRequest;
import com.tgss.mnp.model.MobileOperator;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PortingRequestService {

    PortingRequestResponse submit(SubmitPortingRequest request, MobileOperator recipient);

    PortingRequestResponse accept(Long id, MobileOperator caller);

    PortingRequestResponse reject(Long id, MobileOperator caller);

    PortingRequestResponse findById(Long id, MobileOperator caller);

    Page<PortingRequestResponse> findVisible(MobileOperator caller, Pageable pageable);

    int cancelExpired();
}
