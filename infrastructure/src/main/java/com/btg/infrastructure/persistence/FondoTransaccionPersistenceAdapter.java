package com.btg.infrastructure.persistence;

import com.btg.domain.model.FondoTransaccion;
import com.btg.domain.port.FondoTransaccionRepository;
import com.btg.infrastructure.persistence.entity.FondoTransaccionEntity;
import com.btg.infrastructure.persistence.repository.FondoTransaccionR2dbcRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import static com.btg.infrastructure.persistence.constants.DbMessages.*;

@Slf4j
@Component
@RequiredArgsConstructor
public class FondoTransaccionPersistenceAdapter implements FondoTransaccionRepository {

    private final FondoTransaccionR2dbcRepository repo;

    @SuppressWarnings("null")
    @Override
    public Mono<FondoTransaccion> save(FondoTransaccion transaccion) {
        log.debug(FONDO_SAVE_INFO, transaccion.getIdCliente(), transaccion.getIdProducto());
        return repo.save(toEntity(transaccion))
                .doOnNext(e -> log.debug(FONDO_SAVE_OK, e.getIdTransaccion()))
                .map(this::toDomain);
    }

    @Override
    public Flux<FondoTransaccion> findByIdCliente(Long idCliente) {
        log.debug(FONDO_FIND_CLIENTE_INFO, idCliente);
        return repo.findByIdCliente(idCliente)
                .map(this::toDomain);
    }

    @Override
    public Flux<FondoTransaccion> findByIdProducto(Long idProducto) {
        log.debug(FONDO_FIND_PRODUCTO_INFO, idProducto);
        return repo.findByIdProducto(idProducto)
                .map(this::toDomain);
    }

    @Override
    public Mono<FondoTransaccion> findLastAperturaByClienteAndProducto(Long idCliente, Long idProducto) {
        log.debug(FONDO_FIND_LAST_APERTURA, idCliente, idProducto);
        return repo.findLastAperturaByClienteAndProducto(idCliente, idProducto)
                .map(this::toDomain);
    }

    private FondoTransaccion toDomain(FondoTransaccionEntity e) {
        return FondoTransaccion.builder()
                .idTransaccion(e.getIdTransaccion())
                .idCliente(e.getIdCliente())
                .idProducto(e.getIdProducto())
                .tipoMovimiento(e.getTipoMovimiento())
                .monto(e.getMonto())
                .tipoNotificacion(e.getTipoNotificacion())
                .telefono(e.getTelefono())
                .email(e.getEmail())
                .fechaCreacion(e.getFechaCreacion())
                .build();
    }

    private FondoTransaccionEntity toEntity(FondoTransaccion t) {
        return FondoTransaccionEntity.builder()
                .idCliente(t.getIdCliente())
                .idProducto(t.getIdProducto())
                .tipoMovimiento(t.getTipoMovimiento())
                .monto(t.getMonto())
                .tipoNotificacion(t.getTipoNotificacion())
                .telefono(t.getTelefono())
                .email(t.getEmail())
                .fechaCreacion(t.getFechaCreacion())
                .build();
    }
}
