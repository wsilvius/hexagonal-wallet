package com.btg.domain.port;

import com.btg.domain.model.Producto;
import reactor.core.publisher.Mono;

public interface ProductoRepository {
    Mono<Producto> findById(Long idProducto);
}
