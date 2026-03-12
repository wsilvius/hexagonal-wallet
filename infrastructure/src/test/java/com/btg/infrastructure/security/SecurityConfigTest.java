package com.btg.infrastructure.security;

import com.btg.application.usecase.CancelarFondoUseCase;
import com.btg.application.usecase.ConsultarTransaccionesUseCase;
import com.btg.application.usecase.SuscribirFondoUseCase;
import com.btg.domain.model.FondoTransaccion;
import com.btg.infrastructure.api.FondoController;
import com.btg.infrastructure.api.dto.SuscripcionRequest;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@WebFluxTest(FondoController.class)
@Import({SecurityConfig.class, JwtReactiveAuthManager.class, JwtUtil.class})
@TestPropertySource(properties = "jwt.secret=btg-secret-key-2026-secret-at-least-256-bits-long")
class SecurityConfigTest {

    private static final String SECRET = "btg-secret-key-2026-secret-at-least-256-bits-long";

    @Autowired
    WebTestClient webTestClient;

    @MockBean SuscribirFondoUseCase suscribirFondoUseCase;
    @MockBean CancelarFondoUseCase cancelarFondoUseCase;
    @MockBean ConsultarTransaccionesUseCase consultarTransaccionesUseCase;

    private String clienteToken;
    private String adminToken;

    @BeforeEach
    void setUp() {
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        clienteToken = Jwts.builder().claim("perfil", "CLIENTE").signWith(key).compact();
        adminToken   = Jwts.builder().claim("perfil", "ADMIN").signWith(key).compact();
    }

    @Test
    void sin_token_retorna_401() {
        webTestClient.get()
                .uri("/api/fondos/transacciones/cliente/1")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void cliente_en_ruta_transacciones_retorna_403() {
        webTestClient.get()
                .uri("/api/fondos/transacciones/cliente/1")
                .header("Authorization", "Bearer " + clienteToken)
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    void admin_en_ruta_transacciones_retorna_200() {
        FondoTransaccion t = FondoTransaccion.builder()
                .idTransaccion(1L).idCliente(1L).idProducto(1L)
                .tipoMovimiento("APERTURA").monto(new BigDecimal("75000"))
                .tipoNotificacion("SMS").telefono("3001234567")
                .fechaCreacion(LocalDateTime.now())
                .build();
        when(consultarTransaccionesUseCase.porCliente(anyLong())).thenReturn(Flux.just(t));

        webTestClient.get()
                .uri("/api/fondos/transacciones/cliente/1")
                .header("Authorization", "Bearer " + adminToken)
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void cliente_en_ruta_suscribir_retorna_201() {
        FondoTransaccion t = FondoTransaccion.builder()
                .idTransaccion(1L).idCliente(1L).idProducto(1L)
                .tipoMovimiento("APERTURA").monto(new BigDecimal("75000"))
                .tipoNotificacion("SMS").telefono("3001234567")
                .fechaCreacion(LocalDateTime.now())
                .build();
        when(suscribirFondoUseCase.suscribir(anyLong(), anyLong(), any(), anyString(), any(), any()))
                .thenReturn(Mono.just(t));

        SuscripcionRequest req = new SuscripcionRequest();
        req.setIdCliente(1L);
        req.setIdProducto(1L);
        req.setMonto(new BigDecimal("75000"));
        req.setTipoNotificacion("SMS");
        req.setTelefono("3001234567");

        webTestClient.post()
                .uri("/api/fondos/suscribir")
                .header("Authorization", "Bearer " + clienteToken)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(req)
                .exchange()
                .expectStatus().isCreated();
    }
}
