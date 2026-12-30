package com.tenant_service.services;

import com.tenant_service.exceptions.InvalidTenantDataException;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Regole uniche per domini e slug, cosi' "WWW.Negozio.com", "www.negozio.com:443" e "www.negozio.com."
 * sono lo stesso host sia quando lo salvi sia quando un servizio lo risolve.
 */
public final class DomainNormalizer {

    /** Etichette DNS: 1-63 caratteri [a-z0-9-], senza trattino iniziale/finale. IDN solo in punycode (xn--). */
    private static final Pattern LABEL = Pattern.compile("^[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?$");
    private static final int MAX_DOMAIN_LENGTH = 253;

    /** 3-50 caratteri, minuscole/cifre/trattini, senza trattino iniziale/finale. */
    private static final Pattern SLUG = Pattern.compile("^[a-z0-9][a-z0-9-]{1,48}[a-z0-9]$");
    /** Slug che un giorno potrebbero diventare sottodomini della piattaforma. */
    private static final Set<String> RESERVED_SLUGS = Set.of(
            "admin", "api", "app", "www", "mail", "platform", "internal", "static", "assets", "status", "support");

    private DomainNormalizer() {
    }

    /**
     * Per la risoluzione: accetta il valore di un header Host ("Negozio.com:8080") e restituisce
     * l'host normalizzato, oppure {@code null} se non e' un host valido (nessun tenant trovabile).
     */
    public static String normalizeHost(String rawHost) {
        if (rawHost == null) {
            return null;
        }
        String host = rawHost.trim().toLowerCase(Locale.ROOT);
        int colon = host.lastIndexOf(':');
        if (colon >= 0) {
            String port = host.substring(colon + 1);
            if (!port.chars().allMatch(Character::isDigit)) {
                return null; // IPv6 o spazzatura: nessun tenant
            }
            host = host.substring(0, colon);
        }
        host = stripTrailingDot(host);
        return isValidDomain(host) ? host : null;
    }

    /**
     * Per i domini inseriti dal gestore: niente porta, niente schema, niente percorso.
     *
     * @throws InvalidTenantDataException se non e' un nome di dominio valido
     */
    public static String normalizeDomain(String rawDomain) {
        String domain = rawDomain == null ? "" : stripTrailingDot(rawDomain.trim().toLowerCase(Locale.ROOT));
        if (!isValidDomain(domain)) {
            throw new InvalidTenantDataException("INVALID_DOMAIN",
                    "Dominio non valido: '" + rawDomain + "'. Indica solo il nome host, es. www.negozio.com");
        }
        return domain;
    }

    /** @throws InvalidTenantDataException se lo slug non rispetta il formato o e' riservato */
    public static String normalizeSlug(String rawSlug) {
        String slug = rawSlug == null ? "" : rawSlug.trim().toLowerCase(Locale.ROOT);
        if (!SLUG.matcher(slug).matches() || slug.contains("--")) {
            throw new InvalidTenantDataException("INVALID_SLUG",
                    "Slug non valido: 3-50 caratteri tra minuscole, cifre e trattini singoli, senza trattino iniziale o finale");
        }
        if (RESERVED_SLUGS.contains(slug)) {
            throw new InvalidTenantDataException("INVALID_SLUG", "Slug riservato: '" + slug + "'");
        }
        return slug;
    }

    private static boolean isValidDomain(String domain) {
        if (domain.isEmpty() || domain.length() > MAX_DOMAIN_LENGTH) {
            return false;
        }
        for (String label : domain.split("\\.", -1)) {
            if (!LABEL.matcher(label).matches()) {
                return false;
            }
        }
        return true;
    }

    private static String stripTrailingDot(String value) {
        return value.endsWith(".") ? value.substring(0, value.length() - 1) : value;
    }
}
