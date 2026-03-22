package com.qualisys.e_permit.service;

import com.qualisys.e_permit.config.TenantContext;
import com.qualisys.e_permit.model.Payment;
import com.qualisys.e_permit.model.Permit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class PermitPaymentService {
    private static final Logger log = LoggerFactory.getLogger(PermitPaymentService.class);
    private final PaymentService paymentService;
    private final PermitService permitService;

    public PermitPaymentService(PaymentService paymentService, PermitService permitService) {
        this.paymentService = paymentService;
        this.permitService = permitService;
    }

    public Permit createPermit(String tenantId, String applicantName, String description) {
        log.info("[TENANT:{}] createPermit — schema in ThreadLocal='{}'", tenantId, TenantContext.getCurrentTenant());
        Payment payment = paymentService.processPayment(tenantId, applicantName);
        return permitService.createPermit(tenantId, applicantName, description, payment);
    }
}
