package com.tenant_service.exceptions;

import lombok.Getter;

/** 400: dati non validi. {@code code} va nella risposta (es. INVALID_SLUG, INVALID_DOMAIN). */
@Getter
public class InvalidTenantDataException extends RuntimeException {

    private final String code;

    public InvalidTenantDataException(String code, String message) {
        super(message);
        this.code = code;
    }
}
