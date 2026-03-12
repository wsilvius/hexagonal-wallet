package com.btg.infrastructure.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

import static com.btg.infrastructure.security.constants.SecurityMessages.*;

@Slf4j
@Component
public class JwtUtil {

    private final SecretKey secretKey;

    public JwtUtil(@Value("${jwt.secret}") String secret) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Parsea el token y devuelve el valor del claim 'perfil', o null si el token es inválido.
     */
    public String extractPerfil(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            String perfil = claims.get(CLAIM_PERFIL, String.class);
            if (perfil == null) {
                log.warn(JWT_PERFIL_MISSING);
                return null;
            }
            return perfil;
        } catch (JwtException | IllegalArgumentException e) {
            log.warn(JWT_INVALID, e.getMessage());
            return null;
        }
    }
}
