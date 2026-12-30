package com.tgss.mnp.service.impl;

import com.tgss.mnp.config.PortingProperties;
import com.tgss.mnp.dto.PortingRequestResponse;
import com.tgss.mnp.dto.SubmitPortingRequest;
import com.tgss.mnp.exception.OperatorNotAllowedException;
import com.tgss.mnp.exception.PendingPortingRequestExistsException;
import com.tgss.mnp.exception.PortingRequestNotFoundException;
import com.tgss.mnp.exception.SameOperatorPortingException;
import com.tgss.mnp.mapper.PortingRequestMapper;
import com.tgss.mnp.model.MobileOperator;
import com.tgss.mnp.model.PortingRequest;
import com.tgss.mnp.model.enums.PortingRequestStatus;
import com.tgss.mnp.repository.PortingRequestRepository;
import com.tgss.mnp.service.PhoneNumberService;
import com.tgss.mnp.service.PortingRequestService;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PortingRequestServiceImpl implements PortingRequestService {

    private final PortingRequestRepository repository;
    private final PhoneNumberService phoneNumberService;
    private final PortingRequestMapper mapper;
    private final PortingProperties properties;
    private final Clock clock;

    @Override
    @Transactional
    public PortingRequestResponse submit(SubmitPortingRequest request, MobileOperator recipient) {
        String phoneNumber = request.phoneNumber();
        if (repository.existsByPhoneNumberAndStatus(phoneNumber, PortingRequestStatus.PENDING)) {
            throw new PendingPortingRequestExistsException(phoneNumber);
        }
        MobileOperator donor = phoneNumberService.resolveCurrentHolder(phoneNumber);
        if (recipient.isSameAs(donor)) {
            throw new SameOperatorPortingException(phoneNumber, recipient.getOrganizationKey());
        }
        PortingRequest saved = repository.save(
                PortingRequest.submit(phoneNumber, recipient, donor, clock.instant()));
        log.info("Porting request {} submitted by {}", saved.getId(), recipient.getOrganizationKey());
        return mapper.toResponse(saved);
    }

    @Override
    @Transactional
    public PortingRequestResponse accept(Long id, MobileOperator caller) {
        PortingRequest request = findForDonor(id, caller);
        request.accept(clock.instant());
        log.info("Porting request {} accepted by {}", id, caller.getOrganizationKey());
        return mapper.toResponse(request);
    }

    @Override
    @Transactional
    public PortingRequestResponse reject(Long id, MobileOperator caller) {
        PortingRequest request = findForDonor(id, caller);
        request.reject(clock.instant());
        log.info("Porting request {} rejected by {}", id, caller.getOrganizationKey());
        return mapper.toResponse(request);
    }

    @Override
    @Transactional(readOnly = true)
    public PortingRequestResponse findById(Long id, MobileOperator caller) {
        return mapper.toResponse(findVisibleRequest(id, caller));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PortingRequestResponse> findVisible(MobileOperator caller, Pageable pageable) {
        Pageable unsorted = pageable.isPaged() ? withoutSort(pageable) : Pageable.unpaged();
        return repository.findVisibleTo(caller.getId(), unsorted).map(mapper::toResponse);
    }

    @Override
    @Transactional
    public int cancelExpired() {
        Instant now = clock.instant();
        return repository.cancelPendingRequestedBefore(now.minus(properties.timeout()), now);
    }

    private Pageable withoutSort(Pageable pageable) {
        int lastPage = Integer.MAX_VALUE / pageable.getPageSize();
        return PageRequest.of(Math.min(pageable.getPageNumber(), lastPage), pageable.getPageSize());
    }

    private PortingRequest findForDonor(Long id, MobileOperator caller) {
        PortingRequest request = findVisibleRequest(id, caller);
        if (!request.getDonorOperator().isSameAs(caller)) {
            throw new OperatorNotAllowedException(id, caller.getOrganizationKey());
        }
        return request;
    }

    private PortingRequest findVisibleRequest(Long id, MobileOperator caller) {
        return repository.findById(id)
                .filter(request -> isVisibleTo(request, caller))
                .orElseThrow(() -> new PortingRequestNotFoundException(id));
    }

    private boolean isVisibleTo(PortingRequest request, MobileOperator caller) {
        return request.getStatus() == PortingRequestStatus.ACCEPTED
                || request.getRecipientOperator().isSameAs(caller)
                || request.getDonorOperator().isSameAs(caller);
    }
}
