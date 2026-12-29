package com.tgss.mnp.controller;

import com.tgss.mnp.controller.support.CurrentOperator;
import com.tgss.mnp.dto.PageResponse;
import com.tgss.mnp.dto.PortingRequestResponse;
import com.tgss.mnp.dto.SubmitPortingRequest;
import com.tgss.mnp.model.MobileOperator;
import com.tgss.mnp.service.PortingRequestService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/porting-requests")
@RequiredArgsConstructor
public class PortingRequestController {

    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_PAGE = Integer.MAX_VALUE / MAX_PAGE_SIZE;

    private final PortingRequestService service;

    @PostMapping
    public ResponseEntity<PortingRequestResponse> submit(@CurrentOperator MobileOperator caller,
            @Valid @RequestBody SubmitPortingRequest request) {
        PortingRequestResponse response = service.submit(request, caller);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}")
                .build(response.id());
        return ResponseEntity.created(location).body(response);
    }

    @PostMapping("/{id}/accept")
    public PortingRequestResponse accept(@CurrentOperator MobileOperator caller, @PathVariable Long id) {
        return service.accept(id, caller);
    }

    @PostMapping("/{id}/reject")
    public PortingRequestResponse reject(@CurrentOperator MobileOperator caller, @PathVariable Long id) {
        return service.reject(id, caller);
    }

    @GetMapping("/{id}")
    public PortingRequestResponse findById(@CurrentOperator MobileOperator caller, @PathVariable Long id) {
        return service.findById(id, caller);
    }

    @GetMapping
    public PageResponse<PortingRequestResponse> findVisible(@CurrentOperator MobileOperator caller,
            @RequestParam(defaultValue = "0") @Min(0) @Max(MAX_PAGE) int page,
            @RequestParam(defaultValue = "20") @Min(1) int size) {
        PageRequest pageRequest = PageRequest.of(page, Math.min(size, MAX_PAGE_SIZE));
        return PageResponse.from(service.findVisible(caller, pageRequest));
    }
}
