package com.btg.infrastructure.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.ReactiveAuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.List;

import static com.btg.infrastructure.security.constants.SecurityMessages.*;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtReactiveAuthManager implements ReactiveAuthenticationManager {

    private final JwtUtil jwtUtil;

    @Override
    public Mono<Authentication> authenticate(Authentication authentication) {
        String token = authentication.getCredentials().toString();
        String perfil = jwtUtil.extractPerfil(token);

        if (perfil == null) {
            return Mono.error(new BadCredentialsException("Token JWT invalido"));
        }

        String role = "CLIENTE".equalsIgnoreCase(perfil) ? ROLE_CLIENTE : ROLE_ADMIN;
        log.debug(JWT_AUTH_OK, perfil);

        return Mono.just(new UsernamePasswordAuthenticationToken(
                perfil, null, List.of(new SimpleGrantedAuthority(role))
        ));
    }
}
