package com.qualisys.e_permit.service;

import com.qualisys.e_permit.config.TenantContext;
import com.qualisys.e_permit.dto.PermitSummaryResponse;
import com.qualisys.e_permit.model.Payment;
import com.qualisys.e_permit.model.Permit;
import com.qualisys.e_permit.model.PermitCreatedEvent;
import com.qualisys.e_permit.repository.PermitRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PermitService {

    private static final Logger log = LoggerFactory.getLogger(PermitService.class);

    private final PermitRepository repository;
    private final ApplicationEventPublisher eventPublisher;

    public PermitService(PermitRepository repository,  ApplicationEventPublisher eventPublisher) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public Permit createPermit(String tenantId, String applicantName, String description, Payment payment) {
        Permit permit = Permit.builder()
                .applicantName(applicantName)
                .description(description)
                .build();
        payment.setPermit(permit);
        permit.getPayments().add(payment);
        permit = repository.save(permit);
        log.info("[TENANT:{}] Permit saved — id={}, schema in ThreadLocal='{}'",
                tenantId, permit.getId(), TenantContext.getCurrentTenant());
        eventPublisher.publishEvent(new PermitCreatedEvent(permit.getId(), tenantId, applicantName));
        return permit;
    }

    @Transactional(readOnly = true)
    public List<PermitSummaryResponse> getSummary(String tenantId) {
        log.info("[TENANT:{}] getSummary — schema in ThreadLocal='{}'", tenantId, TenantContext.getCurrentTenant());
        return repository.findAll().stream().map(PermitSummaryResponse::from).toList();
    }
}
