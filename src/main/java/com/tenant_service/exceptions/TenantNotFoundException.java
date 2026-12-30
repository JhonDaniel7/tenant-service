package com.tenant_service.exceptions;

import lombok.Getter;

/** 404: tenant, dominio o host sconosciuto. {@code code}: TENANT_NOT_FOUND, DOMAIN_NOT_FOUND. */
@Getter
public class TenantNotFoundException extends RuntimeException {

    private final String code;

    public TenantNotFoundException(String code, String message) {
        super(message);
        this.code = code;
    }
}
