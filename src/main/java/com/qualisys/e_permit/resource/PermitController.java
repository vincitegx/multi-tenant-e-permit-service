package com.qualisys.e_permit.resource;

import com.qualisys.e_permit.config.TenantContext;
import com.qualisys.e_permit.dto.CreatePermitRequest;
import com.qualisys.e_permit.dto.PermitResponse;
import com.qualisys.e_permit.dto.PermitSummaryResponse;
import com.qualisys.e_permit.service.PermitPaymentService;
import com.qualisys.e_permit.service.PermitService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("api/permits")
@Validated
public class PermitController {

    private static final Logger log = LoggerFactory.getLogger(PermitController.class);

    private final PermitPaymentService permitPaymentService;
    private final PermitService permitService;

    public PermitController(PermitPaymentService permitPaymentService, PermitService permitService) {
        this.permitPaymentService = permitPaymentService;
        this.permitService = permitService;
    }

    @PostMapping
    public ResponseEntity<PermitResponse> create(@Valid @RequestBody CreatePermitRequest request) {
        String tenantId = TenantContext.getCurrentTenant();
        log.info("[TENANT:{}] POST /api/permits — applicant='{}'", tenantId, request.applicantName());
        PermitResponse response = PermitResponse.from(
                permitPaymentService.createPermit(tenantId, request.applicantName(), request.description()));
        log.info("[TENANT:{}] Permit created — id={}", tenantId, response.id());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("summary")
    public ResponseEntity<List<PermitSummaryResponse>> summary() {
        String tenantId = TenantContext.getCurrentTenant();
        log.info("[TENANT:{}] GET /api/permits/summary", tenantId);
        return ResponseEntity.ok(permitService.getSummary(tenantId));
    }
}
