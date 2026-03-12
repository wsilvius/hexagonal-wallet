package com.btg.application.usecase;

import com.btg.domain.exception.BusinessNotFoundException;
import com.btg.domain.model.FondoTransaccion;
import com.btg.domain.port.FondoTransaccionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConsultarTransaccionesUseCaseTest {

    @Mock FondoTransaccionRepository fondoTransaccionRepository;

    @InjectMocks ConsultarTransaccionesUseCase useCase;

    private FondoTransaccion transaccion;

    @BeforeEach
    void setUp() {
        transaccion = FondoTransaccion.builder()
                .idTransaccion(1L).idCliente(1L).idProducto(1L)
                .tipoMovimiento("APERTURA").monto(new BigDecimal("75000"))
                .tipoNotificacion("SMS").fechaCreacion(LocalDateTime.now())
                .build();
    }

    @Test
    void porCliente_retorna_transacciones_existentes() {
        when(fondoTransaccionRepository.findByIdCliente(1L)).thenReturn(Flux.just(transaccion));

        StepVerifier.create(useCase.porCliente(1L))
                .assertNext(t -> assertThat(t.getIdTransaccion()).isEqualTo(1L))
                .verifyComplete();
    }

    @Test
    void porCliente_lanza_error_cuando_no_hay_transacciones() {
        when(fondoTransaccionRepository.findByIdCliente(99L)).thenReturn(Flux.empty());

        StepVerifier.create(useCase.porCliente(99L))
                .expectError(BusinessNotFoundException.class)
                .verify();
    }

    @Test
    void porProducto_retorna_transacciones_existentes() {
        when(fondoTransaccionRepository.findByIdProducto(1L)).thenReturn(Flux.just(transaccion));

        StepVerifier.create(useCase.porProducto(1L))
                .assertNext(t -> assertThat(t.getIdTransaccion()).isEqualTo(1L))
                .verifyComplete();
    }

    @Test
    void porProducto_lanza_error_cuando_no_hay_transacciones() {
        when(fondoTransaccionRepository.findByIdProducto(99L)).thenReturn(Flux.empty());

        StepVerifier.create(useCase.porProducto(99L))
                .expectError(BusinessNotFoundException.class)
                .verify();
    }
}
