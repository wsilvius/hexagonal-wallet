package com.btg.infrastructure.persistence.repository;

import com.btg.infrastructure.persistence.entity.FondoTransaccionEntity;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import static com.btg.infrastructure.persistence.constants.DbQueries.FONDO_FIND_LAST_APERTURA;

@Repository
public interface FondoTransaccionR2dbcRepository extends ReactiveCrudRepository<FondoTransaccionEntity, Long> {
    Flux<FondoTransaccionEntity> findByIdCliente(Long idCliente);
    Flux<FondoTransaccionEntity> findByIdProducto(Long idProducto);

    @Query(FONDO_FIND_LAST_APERTURA)
    Mono<FondoTransaccionEntity> findLastAperturaByClienteAndProducto(Long idCliente, Long idProducto);
}
