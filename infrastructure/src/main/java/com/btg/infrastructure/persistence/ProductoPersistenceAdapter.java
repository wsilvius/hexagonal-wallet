package com.btg.infrastructure.persistence;

import com.btg.domain.model.Producto;
import com.btg.domain.port.ProductoRepository;
import com.btg.infrastructure.persistence.entity.ProductoEntity;
import com.btg.infrastructure.persistence.repository.ProductoR2dbcRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import static com.btg.infrastructure.persistence.constants.DbMessages.*;

@Slf4j
@Component
@RequiredArgsConstructor
public class ProductoPersistenceAdapter implements ProductoRepository {

    private final ProductoR2dbcRepository repo;

    @SuppressWarnings("null")
    @Override
    public Mono<Producto> findById(Long idProducto) {
        log.debug(PRODUCTO_FIND_INFO, idProducto);
        return repo.findById(idProducto)
                .doOnNext(e -> log.debug(PRODUCTO_FIND_OK, e.getIdProducto(), e.getNombre()))
                .switchIfEmpty(Mono.fromRunnable(() -> log.warn(PRODUCTO_FIND_EMPTY, idProducto)))
                .map(this::toDomain);
    }

    private Producto toDomain(ProductoEntity e) {
        return Producto.builder()
                .idProducto(e.getIdProducto())
                .nombre(e.getNombre())
                .montoMinimo(e.getMontoMinimo())
                .categoria(e.getCategoria())
                .build();
    }
}
