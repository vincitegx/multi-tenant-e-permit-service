package com.qualisys.e_permit.dto;

import com.qualisys.e_permit.model.Payment;
import com.qualisys.e_permit.model.PaymentStatus;

import java.time.Instant;

public record PaymentResponse(Long id, String transactionId, PaymentStatus status, Instant paidAt) {

    public static PaymentResponse from(Payment payment) {
        return new PaymentResponse(
                payment.getId(),
                payment.getTransactionId(),
                payment.getStatus(),
                payment.getPaidAt()
        );
    }
}
