package com.tenant_service.services;

import com.tenant_service.exceptions.InvalidTenantDataException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DomainNormalizerTest {

    @Test
    void normalizeHost_lowercasesAndStripsPortAndTrailingDot() {
        assertThat(DomainNormalizer.normalizeHost("WWW.Negozio.COM")).isEqualTo("www.negozio.com");
        assertThat(DomainNormalizer.normalizeHost("negozio.com:8080")).isEqualTo("negozio.com");
        assertThat(DomainNormalizer.normalizeHost(" negozio.com. ")).isEqualTo("negozio.com");
        assertThat(DomainNormalizer.normalizeHost("localhost:4200")).isEqualTo("localhost");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "neg ozio.com", "-negozio.com", "negozio-.com", "negozio..com",
            "negozio.com:abc", "[::1]:8080", "https://negozio.com", "negozio.com/path", "negozio_shop.com"})
    void normalizeHost_returnsNullForInvalidHosts(String host) {
        assertThat(DomainNormalizer.normalizeHost(host)).isNull();
    }

    @Test
    void normalizeHost_null() {
        assertThat(DomainNormalizer.normalizeHost(null)).isNull();
    }

    @Test
    void normalizeDomain_acceptsPunycodeAndLowercases() {
        assertThat(DomainNormalizer.normalizeDomain("Shop.XN--caf-dma.com")).isEqualTo("shop.xn--caf-dma.com");
    }

    @ParameterizedTest
    @ValueSource(strings = {"negozio.com:443", "https://negozio.com", "negozio.com/", ""})
    void normalizeDomain_rejectsAnythingButAHostName(String domain) {
        assertThatThrownBy(() -> DomainNormalizer.normalizeDomain(domain))
                .isInstanceOf(InvalidTenantDataException.class)
                .extracting("code").isEqualTo("INVALID_DOMAIN");
    }

    @Test
    void normalizeDomain_rejectsLabelLongerThan63() {
        assertThatThrownBy(() -> DomainNormalizer.normalizeDomain("a".repeat(64) + ".com"))
                .isInstanceOf(InvalidTenantDataException.class);
        assertThat(DomainNormalizer.normalizeDomain("a".repeat(63) + ".com")).isEqualTo("a".repeat(63) + ".com");
    }

    @Test
    void normalizeSlug_trimsAndLowercases() {
        assertThat(DomainNormalizer.normalizeSlug("  Negozio-Cugina ")).isEqualTo("negozio-cugina");
    }

    @ParameterizedTest
    @ValueSource(strings = {"ab", "-negozio", "negozio-", "nego--zio", "negozio cugina", "negozio_cugina", "admin", "www"})
    void normalizeSlug_rejectsInvalidOrReserved(String slug) {
        assertThatThrownBy(() -> DomainNormalizer.normalizeSlug(slug))
                .isInstanceOf(InvalidTenantDataException.class)
                .extracting("code").isEqualTo("INVALID_SLUG");
    }

    @Test
    void normalizeSlug_rejectsTooLong() {
        assertThatThrownBy(() -> DomainNormalizer.normalizeSlug("a".repeat(51)))
                .isInstanceOf(InvalidTenantDataException.class);
    }
}
