package com.btg.infrastructure.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.authentication.AuthenticationWebFilter;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import reactor.core.publisher.Mono;

import static com.btg.infrastructure.security.constants.SecurityMessages.*;

@Slf4j
@Configuration
@EnableWebFluxSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtReactiveAuthManager jwtReactiveAuthManager;

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {

        AuthenticationWebFilter jwtFilter = new AuthenticationWebFilter(jwtReactiveAuthManager);

        jwtFilter.setServerAuthenticationConverter(exchange -> {
            String header = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
            if (header == null || !header.startsWith("Bearer ")) {
                return Mono.empty();
            }
            return Mono.just(new UsernamePasswordAuthenticationToken(null, header.substring(7)));
        });

        // Sin sesión: no guardar en WebSession
        jwtFilter.setSecurityContextRepository(NoOpServerSecurityContextRepository.getInstance());

        // Propaga la autenticación al Reactor Context para que AuthorizationWebFilter la vea
        jwtFilter.setAuthenticationSuccessHandler((webFilterExchange, authentication) -> {
            SecurityContextImpl context = new SecurityContextImpl(authentication);
            return webFilterExchange.getChain()
                    .filter(webFilterExchange.getExchange())
                    .contextWrite(ReactiveSecurityContextHolder.withSecurityContext(Mono.just(context)));
        });

        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                .addFilterAt(jwtFilter, SecurityWebFiltersOrder.AUTHENTICATION)
                .authorizeExchange(exchanges -> exchanges
                        .pathMatchers("/api/fondos/transacciones/**").hasRole("ADMIN")
                        .pathMatchers("/api/fondos/suscribir", "/api/fondos/cancelar")
                                .hasAnyRole("CLIENTE", "ADMIN")
                        .anyExchange().denyAll()
                )
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((exchange, e) -> {
                            log.warn(JWT_MISSING);
                            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                            return exchange.getResponse().setComplete();
                        })
                        .accessDeniedHandler((exchange, e) -> {
                            String path = exchange.getRequest().getPath().value();
                            exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
                            return exchange.getPrincipal()
                                    .doOnNext(p -> log.warn(JWT_ACCESS_DENIED, path, p.getName()))
                                    .then(exchange.getResponse().setComplete());
                        })
                )
                .build();
    }
}

