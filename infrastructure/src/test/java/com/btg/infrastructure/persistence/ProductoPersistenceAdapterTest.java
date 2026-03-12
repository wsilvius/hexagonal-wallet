package com.btg.infrastructure.persistence;

import com.btg.infrastructure.persistence.entity.ProductoEntity;
import com.btg.infrastructure.persistence.repository.ProductoR2dbcRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductoPersistenceAdapterTest {

    @Mock ProductoR2dbcRepository repo;

    @InjectMocks ProductoPersistenceAdapter adapter;

    private ProductoEntity entity;

    @BeforeEach
    void setUp() {
        entity = ProductoEntity.builder()
                .idProducto(1L)
                .nombre("FPV_RECAUDADORA")
                .montoMinimo(new BigDecimal("75000"))
                .categoria("FPV")
                .build();
    }

    @Test
    void findById_cuando_existe_retorna_producto() {
        when(repo.findById(1L)).thenReturn(Mono.just(entity));

        StepVerifier.create(adapter.findById(1L))
                .assertNext(p -> {
                    assertThat(p.getIdProducto()).isEqualTo(1L);
                    assertThat(p.getNombre()).isEqualTo("FPV_RECAUDADORA");
                    assertThat(p.getMontoMinimo()).isEqualByComparingTo(new BigDecimal("75000"));
                    assertThat(p.getCategoria()).isEqualTo("FPV");
                })
                .verifyComplete();
    }

    @Test
    void findById_cuando_no_existe_retorna_mono_vacio() {
        when(repo.findById(99L)).thenReturn(Mono.empty());

        StepVerifier.create(adapter.findById(99L))
                .verifyComplete();
    }
}
