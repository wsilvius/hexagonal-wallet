package com.btg.domain.port;

import com.btg.domain.model.FondoTransaccion;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface FondoTransaccionRepository {
    Mono<FondoTransaccion> save(FondoTransaccion transaccion);
    Flux<FondoTransaccion> findByIdCliente(Long idCliente);
    Flux<FondoTransaccion> findByIdProducto(Long idProducto);
    Mono<FondoTransaccion> findLastAperturaByClienteAndProducto(Long idCliente, Long idProducto);
}
