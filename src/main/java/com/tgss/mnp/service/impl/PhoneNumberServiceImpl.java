package com.tgss.mnp.service.impl;

import com.tgss.mnp.dto.PhoneNumberStatusResponse;
import com.tgss.mnp.exception.UnknownPhoneNumberException;
import com.tgss.mnp.mapper.PhoneNumberStatusMapper;
import com.tgss.mnp.model.MobileOperator;
import com.tgss.mnp.model.PortingRequest;
import com.tgss.mnp.model.enums.PortingRequestStatus;
import com.tgss.mnp.repository.OperatorNumberRangeRepository;
import com.tgss.mnp.repository.PortingRequestRepository;
import com.tgss.mnp.service.PhoneNumberService;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PhoneNumberServiceImpl implements PhoneNumberService {

    private final PortingRequestRepository portingRequestRepository;
    private final OperatorNumberRangeRepository numberRangeRepository;
    private final PhoneNumberStatusMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public MobileOperator resolveCurrentHolder(String phoneNumber) {
        return findPortedHolder(phoneNumber).orElseGet(() -> findOriginalOperator(phoneNumber));
    }

    @Override
    @Transactional(readOnly = true)
    public PhoneNumberStatusResponse getStatus(String phoneNumber) {
        MobileOperator original = findOriginalOperator(phoneNumber);
        MobileOperator current = findPortedHolder(phoneNumber).orElse(original);
        boolean hasPendingRequest = portingRequestRepository
                .existsByPhoneNumberAndStatus(phoneNumber, PortingRequestStatus.PENDING);
        return mapper.toResponse(phoneNumber, original, current, hasPendingRequest);
    }

    private Optional<MobileOperator> findPortedHolder(String phoneNumber) {
        return portingRequestRepository.findLatestAccepted(phoneNumber)
                .map(PortingRequest::getRecipientOperator);
    }

    private MobileOperator findOriginalOperator(String phoneNumber) {
        return numberRangeRepository.findOriginalOperator(phoneNumber)
                .orElseThrow(() -> new UnknownPhoneNumberException(phoneNumber));
    }
}
