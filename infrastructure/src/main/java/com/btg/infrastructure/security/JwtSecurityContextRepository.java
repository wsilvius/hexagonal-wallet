package com.btg.infrastructure.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.server.context.ServerSecurityContextRepository;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

import static com.btg.infrastructure.security.constants.SecurityMessages.*;

@Slf4j
@RequiredArgsConstructor
public class JwtSecurityContextRepository implements ServerSecurityContextRepository {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtUtil jwtUtil;

    @Override
    public Mono<Void> save(ServerWebExchange exchange, SecurityContext context) {
        return Mono.empty(); // sin sesión: no se persiste nada
    }

    @Override
    public Mono<SecurityContext> load(ServerWebExchange exchange) {
        String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            log.warn(JWT_MISSING);
            return Mono.empty();
        }

        String token = authHeader.substring(BEARER_PREFIX.length());
        String perfil = jwtUtil.extractPerfil(token);

        if (perfil == null) {
            return Mono.empty();
        }

        String role = "CLIENTE".equalsIgnoreCase(perfil) ? ROLE_CLIENTE : ROLE_ADMIN;
        log.debug(JWT_AUTH_OK, perfil);

        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                perfil, null, List.of(new SimpleGrantedAuthority(role))
        );
        return Mono.just(new SecurityContextImpl(auth));
    }
}
