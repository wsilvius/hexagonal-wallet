package com.btg.infrastructure.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtReactiveAuthManagerTest {

    @Mock JwtUtil jwtUtil;

    @InjectMocks JwtReactiveAuthManager authManager;

    @Test
    void authenticate_token_cliente_asigna_role_cliente() {
        UsernamePasswordAuthenticationToken input =
                new UsernamePasswordAuthenticationToken(null, "token.cliente");
        when(jwtUtil.extractPerfil("token.cliente")).thenReturn("CLIENTE");

        StepVerifier.create(authManager.authenticate(input))
                .assertNext(auth -> {
                    assertThat(auth.isAuthenticated()).isTrue();
                    assertThat(auth.getAuthorities())
                            .anyMatch(a -> a.getAuthority().equals("ROLE_CLIENTE"));
                })
                .verifyComplete();
    }

    @Test
    void authenticate_token_admin_asigna_role_admin() {
        UsernamePasswordAuthenticationToken input =
                new UsernamePasswordAuthenticationToken(null, "token.admin");
        when(jwtUtil.extractPerfil("token.admin")).thenReturn("ADMIN");

        StepVerifier.create(authManager.authenticate(input))
                .assertNext(auth -> {
                    assertThat(auth.isAuthenticated()).isTrue();
                    assertThat(auth.getAuthorities())
                            .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
                })
                .verifyComplete();
    }

    @Test
    void authenticate_token_invalido_lanza_bad_credentials() {
        UsernamePasswordAuthenticationToken input =
                new UsernamePasswordAuthenticationToken(null, "token.invalido");
        when(jwtUtil.extractPerfil("token.invalido")).thenReturn(null);

        StepVerifier.create(authManager.authenticate(input))
                .expectError(BadCredentialsException.class)
                .verify();
    }
}
