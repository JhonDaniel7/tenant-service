package com.tenant_service.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.crypto.SecretKey;

/**
 * Verifica i JWT HS256 emessi da ecommerce-bj-employee (stessa JWT_SECRET_KEY di tutta la piattaforma).
 * tenant-service non emette token.
 */
@Service
public class JwtService {

    private static final String ROLE_CLAIM = "role";

    private final SecretKey signingKey;

    public JwtService(@Value("${security.jwt.secret-key}") String secretKey) {
        if (!StringUtils.hasText(secretKey)) {
            throw new IllegalStateException("security.jwt.secret-key vuota: imposta JWT_SECRET_KEY (stesso valore degli altri servizi)");
        }
        this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secretKey));
    }

    /** @return i claim di un token ben formato, firmato correttamente e non scaduto; altrimenti {@code null}. */
    public Claims parseValid(String token) {
        try {
            return Jwts.parserBuilder()
                    .setSigningKey(signingKey)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }

    public static String role(Claims claims) {
        return claims.get(ROLE_CLAIM, String.class);
    }
}
