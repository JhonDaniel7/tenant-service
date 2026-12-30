package com.tenant_service.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Map;

/**
 * Autenticazione service-to-service: chi presenta la chiave interna (header {@value #HEADER})
 * diventa {@code ROLE_INTERNAL}. Header assente -> anonimo; header sbagliato -> 401 subito.
 */
@Slf4j
public class InternalApiKeyFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Internal-Api-Key";
    public static final String ROLE = "INTERNAL";

    private final String internalApiKey;
    private final ObjectMapper objectMapper;

    public InternalApiKeyFilter(String internalApiKey, ObjectMapper objectMapper) {
        this.internalApiKey = internalApiKey;
        this.objectMapper = objectMapper;
        if (!StringUtils.hasText(internalApiKey)) {
            log.error("security.internal.api-key VUOTA: imposta INTERNAL_API_KEY, altrimenti /api/v1/internal/** risponde sempre 401");
        }
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {

        String presented = request.getHeader(HEADER);

        if (!StringUtils.hasText(presented)) {
            filterChain.doFilter(request, response);
            return;
        }

        if (!matches(presented)) {
            // Mai il valore della chiave nei log
            log.warn("X-Internal-Api-Key rifiutata: {} {} da {}", request.getMethod(), request.getRequestURI(), request.getRemoteAddr());
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            objectMapper.writeValue(response.getWriter(), Map.of("code", "UNAUTHORIZED", "message", "Chiave interna non valida"));
            return;
        }

        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "internal-service", null, List.of(new SimpleGrantedAuthority("ROLE_" + ROLE))));

        filterChain.doFilter(request, response);
    }

    /** Confronto a tempo costante; una chiave non configurata non corrisponde mai. */
    private boolean matches(String presented) {
        if (!StringUtils.hasText(internalApiKey)) {
            return false;
        }
        return MessageDigest.isEqual(
                internalApiKey.getBytes(StandardCharsets.UTF_8),
                presented.getBytes(StandardCharsets.UTF_8));
    }
}
