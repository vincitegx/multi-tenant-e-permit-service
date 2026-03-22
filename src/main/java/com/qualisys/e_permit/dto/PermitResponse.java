package com.qualisys.e_permit.dto;

import com.qualisys.e_permit.model.Permit;

public record PermitResponse(
        Long id,
        String applicantName,
        String description
) {
    public static PermitResponse from(Permit permit) {
        return new PermitResponse(
                permit.getId(),
                permit.getApplicantName(),
                permit.getDescription()
        );
    }
}
