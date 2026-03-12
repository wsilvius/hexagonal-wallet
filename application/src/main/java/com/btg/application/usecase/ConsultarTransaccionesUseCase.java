package com.btg.application.usecase;

import com.btg.domain.exception.BusinessNotFoundException;
import com.btg.domain.model.FondoTransaccion;
import com.btg.domain.port.FondoTransaccionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;

import static com.btg.application.usecase.constants.UseCaseMessages.*;

@Slf4j
@RequiredArgsConstructor
public class ConsultarTransaccionesUseCase {

    private final FondoTransaccionRepository fondoTransaccionRepository;

    public Flux<FondoTransaccion> porCliente(Long idCliente) {
        log.info(CONSULTAR_CLIENTE_INFO, idCliente);
        return fondoTransaccionRepository.findByIdCliente(idCliente)
                .switchIfEmpty(Flux.error(new BusinessNotFoundException(idCliente.toString(), TRANSACCION_NO_FOUND_CLIENTE)))
                .doOnNext(t -> log.debug(CONSULTAR_OK, t.getIdTransaccion()))
                .doOnError(e -> log.error(CONSULTAR_ERROR, e.getMessage()));
    }

    public Flux<FondoTransaccion> porProducto(Long idProducto) {
        log.info(CONSULTAR_PRODUCTO_INFO, idProducto);
        return fondoTransaccionRepository.findByIdProducto(idProducto)
                .switchIfEmpty(Flux.error(new BusinessNotFoundException(idProducto.toString(), TRANSACCION_NO_FOUND_PRODUCTO)))
                .doOnNext(t -> log.debug(CONSULTAR_OK, t.getIdTransaccion()))
                .doOnError(e -> log.error(CONSULTAR_ERROR, e.getMessage()));
    }
}
