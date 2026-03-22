package com.qualisys.e_permit.service;

import com.qualisys.e_permit.model.Payment;
import com.qualisys.e_permit.model.PaymentStatus;
import org.springframework.stereotype.Service;

@Service
public class PaymentService {
    private final PaymentClient paymentClient;

    public PaymentService(PaymentClient paymentClient) {
        this.paymentClient = paymentClient;
    }

    public Payment processPayment(String tenantId, String applicantName) {
        String transactionId = paymentClient.callPayment(tenantId, applicantName);
        return Payment.builder()
                .transactionId(transactionId)
                .status(PaymentStatus.SUCCESS)
                .build();
    }
}
