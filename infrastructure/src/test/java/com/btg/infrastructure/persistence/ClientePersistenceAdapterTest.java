package com.btg.infrastructure.persistence;

import com.btg.domain.model.Cliente;
import com.btg.infrastructure.persistence.entity.ClienteEntity;
import com.btg.infrastructure.persistence.repository.ClienteR2dbcRepository;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClientePersistenceAdapterTest {

    @Mock ClienteR2dbcRepository repo;

    @InjectMocks ClientePersistenceAdapter adapter;

    private ClienteEntity entity;
    private Cliente domain;

    @BeforeEach
    void setUp() {
        entity = ClienteEntity.builder()
                .idCliente(1L).nombre("Juan García")
                .montoInicial(new BigDecimal("500000"))
                .build();
        domain = Cliente.builder()
                .idCliente(1L).nombre("Juan García")
                .montoInicial(new BigDecimal("500000"))
                .build();
    }

    @Test
    void findById_retorna_cliente_cuando_existe() {
        when(repo.findById(1L)).thenReturn(Mono.just(entity));

        StepVerifier.create(adapter.findById(1L))
                .assertNext(c -> {
                    assertThat(c.getIdCliente()).isEqualTo(1L);
                    assertThat(c.getNombre()).isEqualTo("Juan García");
                    assertThat(c.getMontoInicial()).isEqualByComparingTo(new BigDecimal("500000"));
                })
                .verifyComplete();
    }

    @Test
    void findById_retorna_vacio_cuando_no_existe() {
        when(repo.findById(99L)).thenReturn(Mono.empty());

        StepVerifier.create(adapter.findById(99L))
                .verifyComplete();
    }

    @Test
    void save_persiste_y_retorna_cliente() {
        when(repo.save(any())).thenReturn(Mono.just(entity));

        StepVerifier.create(adapter.save(domain))
                .assertNext(c -> {
                    assertThat(c.getIdCliente()).isEqualTo(1L);
                    assertThat(c.getMontoInicial()).isEqualByComparingTo(new BigDecimal("500000"));
                })
                .verifyComplete();
    }
}
