package com.tenant_service.exceptions;

import lombok.Getter;

/** 409: slug o dominio gia' usati. {@code code}: SLUG_ALREADY_EXISTS, DOMAIN_ALREADY_EXISTS. */
@Getter
public class TenantConflictException extends RuntimeException {

    private final String code;

    public TenantConflictException(String code, String message) {
        super(message);
        this.code = code;
    }
}
