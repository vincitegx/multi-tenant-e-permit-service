package com.qualisys.e_permit.model;

import java.io.Serializable;

public record PermitCreatedEvent(Long permitId, String tenantId, String applicantName) implements Serializable {}
