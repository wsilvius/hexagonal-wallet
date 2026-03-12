package com.btg.infrastructure.persistence;

import com.btg.domain.model.FondoTransaccion;
import com.btg.infrastructure.persistence.entity.FondoTransaccionEntity;
import com.btg.infrastructure.persistence.repository.FondoTransaccionR2dbcRepository;
import org.junit.jupiter.api.BeforeEach;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FondoTransaccionPersistenceAdapterTest {

    @Mock FondoTransaccionR2dbcRepository repo;

    @InjectMocks FondoTransaccionPersistenceAdapter adapter;

    private FondoTransaccionEntity entity;
    private FondoTransaccion domain;

    @BeforeEach
    void setUp() {
        LocalDateTime now = LocalDateTime.now();
        entity = FondoTransaccionEntity.builder()
                .idTransaccion(10L).idCliente(1L).idProducto(1L)
                .tipoMovimiento("APERTURA").monto(new BigDecimal("75000"))
                .tipoNotificacion("SMS").telefono("3001234567")
                .fechaCreacion(now)
                .build();
        domain = FondoTransaccion.builder()
                .idCliente(1L).idProducto(1L)
                .tipoMovimiento("APERTURA").monto(new BigDecimal("75000"))
                .tipoNotificacion("SMS").telefono("3001234567")
                .fechaCreacion(now)
                .build();
    }

    @Test
    void save_persiste_y_retorna_transaccion() {
        when(repo.save(any())).thenReturn(Mono.just(entity));

        StepVerifier.create(adapter.save(domain))
                .assertNext(t -> {
                    assertThat(t.getIdTransaccion()).isEqualTo(10L);
                    assertThat(t.getTipoMovimiento()).isEqualTo("APERTURA");
                    assertThat(t.getMonto()).isEqualByComparingTo(new BigDecimal("75000"));
                })
                .verifyComplete();
    }

    @Test
    void findByIdCliente_retorna_transacciones() {
        when(repo.findByIdCliente(1L)).thenReturn(Flux.just(entity));

        StepVerifier.create(adapter.findByIdCliente(1L))
                .assertNext(t -> assertThat(t.getIdTransaccion()).isEqualTo(10L))
                .verifyComplete();
    }

    @Test
    void findByIdProducto_retorna_transacciones() {
        when(repo.findByIdProducto(1L)).thenReturn(Flux.just(entity));

        StepVerifier.create(adapter.findByIdProducto(1L))
                .assertNext(t -> assertThat(t.getIdTransaccion()).isEqualTo(10L))
                .verifyComplete();
    }

    @Test
    void findLastAperturaByClienteAndProducto_retorna_ultima_apertura() {
        when(repo.findLastAperturaByClienteAndProducto(1L, 1L)).thenReturn(Mono.just(entity));

        StepVerifier.create(adapter.findLastAperturaByClienteAndProducto(1L, 1L))
                .assertNext(t -> {
                    assertThat(t.getIdTransaccion()).isEqualTo(10L);
                    assertThat(t.getTipoMovimiento()).isEqualTo("APERTURA");
                })
                .verifyComplete();
    }

    @Test
    void findLastAperturaByClienteAndProducto_retorna_vacio_cuando_no_existe() {
        when(repo.findLastAperturaByClienteAndProducto(1L, 99L)).thenReturn(Mono.empty());

        StepVerifier.create(adapter.findLastAperturaByClienteAndProducto(1L, 99L))
                .verifyComplete();
    }
}
