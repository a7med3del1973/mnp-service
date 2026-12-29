package com.tgss.mnp.scheduler;

import com.tgss.mnp.service.PortingRequestService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PortingRequestTimeoutJob {

    private final PortingRequestService portingRequestService;

    @Scheduled(fixedDelayString = "${mnp.porting.cancel-check-interval}")
    public void cancelExpiredRequests() {
        int canceled = portingRequestService.cancelExpired();
        if (canceled > 0) {
            log.info("Canceled {} expired porting requests", canceled);
        }
    }
}
