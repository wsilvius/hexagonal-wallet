package com.btg.infrastructure.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.server.ServerWebExchange;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtSecurityContextRepositoryTest {

    @Mock JwtUtil jwtUtil;
    @Mock ServerWebExchange exchange;
    @Mock ServerHttpRequest request;

    JwtSecurityContextRepository repo;

    @BeforeEach
    void setUp() {
        repo = new JwtSecurityContextRepository(jwtUtil);
        when(exchange.getRequest()).thenReturn(request);
    }

    @Test
    void load_token_cliente_retorna_security_context_con_role_cliente() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth("valid.client.token");
        when(request.getHeaders()).thenReturn(headers);
        when(jwtUtil.extractPerfil("valid.client.token")).thenReturn("CLIENTE");

        StepVerifier.create(repo.load(exchange))
                .assertNext(ctx -> {
                    assertThat(ctx.getAuthentication()).isNotNull();
                    assertThat(ctx.getAuthentication().getAuthorities())
                            .anyMatch(a -> a.getAuthority().equals("ROLE_CLIENTE"));
                })
                .verifyComplete();
    }

    @Test
    void load_token_admin_retorna_security_context_con_role_admin() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth("valid.admin.token");
        when(request.getHeaders()).thenReturn(headers);
        when(jwtUtil.extractPerfil("valid.admin.token")).thenReturn("ADMIN");

        StepVerifier.create(repo.load(exchange))
                .assertNext(ctx -> assertThat(ctx.getAuthentication().getAuthorities())
                        .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")))
                .verifyComplete();
    }

    @Test
    void load_sin_header_authorization_retorna_mono_vacio() {
        when(request.getHeaders()).thenReturn(new HttpHeaders());

        StepVerifier.create(repo.load(exchange))
                .verifyComplete();
    }

    @Test
    void load_token_invalido_retorna_mono_vacio() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth("token.invalido");
        when(request.getHeaders()).thenReturn(headers);
        when(jwtUtil.extractPerfil("token.invalido")).thenReturn(null);

        StepVerifier.create(repo.load(exchange))
                .verifyComplete();
    }
}
