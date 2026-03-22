package com.qualisys.e_permit.dto;

import com.qualisys.e_permit.model.Permit;
import com.qualisys.e_permit.model.PermitStatus;

import java.time.Instant;
import java.util.List;

public record PermitSummaryResponse(
        Long id,
        String applicantName,
        PermitStatus status,
        Instant createdAt,
        List<PaymentResponse> payments
) {
    public static PermitSummaryResponse from(Permit permit) {
        List<PaymentResponse> payments = permit.getPayments().stream()
                .map(PaymentResponse::from)
                .toList();
        return new PermitSummaryResponse(
                permit.getId(),
                permit.getApplicantName(),
                permit.getStatus(),
                permit.getCreatedAt(),
                payments
        );
    }
}
