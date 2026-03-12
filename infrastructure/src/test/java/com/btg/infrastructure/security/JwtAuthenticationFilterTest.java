package com.btg.infrastructure.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock JwtUtil jwtUtil;
    @Mock ServerWebExchange exchange;
    @Mock ServerHttpRequest request;
    @Mock ServerHttpResponse response;
    @Mock WebFilterChain chain;

    JwtAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        filter = new JwtAuthenticationFilter(jwtUtil);
        when(exchange.getRequest()).thenReturn(request);
    }

    @Test
    void filter_token_valido_continua_la_cadena_con_auth_en_contexto() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth("valid.token");
        when(request.getHeaders()).thenReturn(headers);
        when(jwtUtil.extractPerfil("valid.token")).thenReturn("CLIENTE");
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain))
                .verifyComplete();

        verify(chain).filter(exchange);
        verifyNoInteractions(response);
    }

    @Test
    void filter_sin_header_devuelve_401_y_no_llama_a_la_cadena() {
        when(exchange.getResponse()).thenReturn(response);
        when(request.getHeaders()).thenReturn(new HttpHeaders());
        when(response.setComplete()).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain))
                .verifyComplete();

        verify(response).setStatusCode(HttpStatus.UNAUTHORIZED);
        verifyNoInteractions(chain);
    }

    @Test
    void filter_token_invalido_devuelve_401_y_no_llama_a_la_cadena() {
        when(exchange.getResponse()).thenReturn(response);
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth("bad.token");
        when(request.getHeaders()).thenReturn(headers);
        when(jwtUtil.extractPerfil("bad.token")).thenReturn(null);
        when(response.setComplete()).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain))
                .verifyComplete();

        verify(response).setStatusCode(HttpStatus.UNAUTHORIZED);
        verifyNoInteractions(chain);
    }
}
