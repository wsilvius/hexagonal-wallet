package com.btg.infrastructure.persistence;

import com.btg.domain.model.Cliente;
import com.btg.domain.port.ClienteRepository;
import com.btg.infrastructure.persistence.entity.ClienteEntity;
import com.btg.infrastructure.persistence.repository.ClienteR2dbcRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import static com.btg.infrastructure.persistence.constants.DbMessages.*;

@Slf4j
@Component
@RequiredArgsConstructor
public class ClientePersistenceAdapter implements ClienteRepository {

    private final ClienteR2dbcRepository repo;

    @SuppressWarnings("null")
    @Override
    public Mono<Cliente> findById(Long idCliente) {
        log.debug(CLIENTE_FIND_INFO, idCliente);
        return repo.findById(idCliente)
                .doOnNext(e -> log.debug(CLIENTE_FIND_OK, e.getIdCliente(), e.getNombre()))
                .switchIfEmpty(Mono.fromRunnable(() -> log.warn(CLIENTE_FIND_EMPTY, idCliente)))
                .map(this::toDomain);
    }

    @SuppressWarnings("null")
    @Override
    public Mono<Cliente> save(Cliente cliente) {
        log.debug(CLIENTE_SAVE_INFO, cliente.getIdCliente(), cliente.getMontoInicial());
        return repo.save(toEntity(cliente))
                .doOnNext(e -> log.debug(CLIENTE_SAVE_OK, e.getIdCliente()))
                .map(this::toDomain);
    }

    private Cliente toDomain(ClienteEntity e) {
        return Cliente.builder()
                .idCliente(e.getIdCliente())
                .nombre(e.getNombre())
                .montoInicial(e.getMontoInicial())
                .build();
    }

    private ClienteEntity toEntity(Cliente c) {
        return ClienteEntity.builder()
                .idCliente(c.getIdCliente())
                .nombre(c.getNombre())
                .montoInicial(c.getMontoInicial())
                .build();
    }
}
