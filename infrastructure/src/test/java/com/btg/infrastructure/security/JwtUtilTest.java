package com.btg.infrastructure.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class JwtUtilTest {

    private static final String SECRET = "btg-secret-key-2026-secret-at-least-256-bits-long";

    private JwtUtil jwtUtil;
    private SecretKey key;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil(SECRET);
        key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void extractPerfil_token_valido_retorna_perfil() {
        String token = Jwts.builder()
                .claim("perfil", "CLIENTE")
                .signWith(key)
                .compact();

        assertThat(jwtUtil.extractPerfil(token)).isEqualTo("CLIENTE");
    }

    @Test
    void extractPerfil_token_invalido_retorna_null() {
        assertThat(jwtUtil.extractPerfil("token.invalido.xyz")).isNull();
    }

    @Test
    void extractPerfil_token_sin_claim_perfil_retorna_null() {
        String token = Jwts.builder()
                .claim("rol", "ADMIN") // claim name incorrecto
                .signWith(key)
                .compact();

        assertThat(jwtUtil.extractPerfil(token)).isNull();
    }
}
