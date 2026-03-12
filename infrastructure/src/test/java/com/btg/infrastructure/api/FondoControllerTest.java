package com.btg.infrastructure.api;

import com.btg.application.usecase.CancelarFondoUseCase;
import com.btg.application.usecase.ConsultarTransaccionesUseCase;
import com.btg.application.usecase.SuscribirFondoUseCase;
import com.btg.domain.model.FondoTransaccion;
import com.btg.infrastructure.api.dto.CancelacionRequest;
import com.btg.infrastructure.api.dto.SuscripcionRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FondoControllerTest {

    @Mock SuscribirFondoUseCase suscribirFondoUseCase;
    @Mock CancelarFondoUseCase cancelarFondoUseCase;
    @Mock ConsultarTransaccionesUseCase consultarTransaccionesUseCase;

    @InjectMocks FondoController controller;

    private static FondoTransaccion transaccion(long id, String tipo) {
        return FondoTransaccion.builder()
                .idTransaccion(id).idCliente(1L).idProducto(1L)
                .tipoMovimiento(tipo).monto(new BigDecimal("75000"))
                .tipoNotificacion("SMS").telefono("3001234567")
                .fechaCreacion(LocalDateTime.now())
                .build();
    }

    @Test
    void suscribir_delega_al_caso_de_uso_y_retorna_resultado() {
        SuscripcionRequest req = new SuscripcionRequest();
        req.setIdCliente(1L);
        req.setIdProducto(1L);
        req.setMonto(new BigDecimal("75000"));
        req.setTipoNotificacion("SMS");
        req.setTelefono("3001234567");

        when(suscribirFondoUseCase.suscribir(1L, 1L, new BigDecimal("75000"), "SMS", "3001234567", null))
                .thenReturn(Mono.just(transaccion(10L, "APERTURA")));

        StepVerifier.create(controller.suscribir(req))
                .assertNext(t -> {
                    assertThat(t.getIdTransaccion()).isEqualTo(10L);
                    assertThat(t.getTipoMovimiento()).isEqualTo("APERTURA");
                })
                .verifyComplete();
    }

    @Test
    void cancelar_delega_al_caso_de_uso_y_retorna_resultado() {
        CancelacionRequest req = new CancelacionRequest();
        req.setIdCliente(1L);
        req.setIdProducto(1L);

        when(cancelarFondoUseCase.cancelar(1L, 1L))
                .thenReturn(Mono.just(transaccion(20L, "CANCELACION")));

        StepVerifier.create(controller.cancelar(req))
                .assertNext(t -> {
                    assertThat(t.getIdTransaccion()).isEqualTo(20L);
                    assertThat(t.getTipoMovimiento()).isEqualTo("CANCELACION");
                })
                .verifyComplete();
    }

    @Test
    void transaccionesPorCliente_retorna_todos_los_elementos() {
        when(consultarTransaccionesUseCase.porCliente(1L))
                .thenReturn(Flux.just(transaccion(1L, "APERTURA"), transaccion(2L, "CANCELACION")));

        StepVerifier.create(controller.transaccionesPorCliente(1L))
                .expectNextCount(2)
                .verifyComplete();
    }

    @Test
    void transaccionesPorProducto_retorna_todos_los_elementos() {
        when(consultarTransaccionesUseCase.porProducto(1L))
                .thenReturn(Flux.just(transaccion(1L, "APERTURA")));

        StepVerifier.create(controller.transaccionesPorProducto(1L))
                .assertNext(t -> assertThat(t.getIdTransaccion()).isEqualTo(1L))
                .verifyComplete();
    }
}
