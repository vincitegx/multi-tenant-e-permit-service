package com.qualisys.e_permit.dto;

import jakarta.validation.constraints.NotBlank;

public record CreatePermitRequest(@NotBlank String applicantName,
                                  String description) {
}
