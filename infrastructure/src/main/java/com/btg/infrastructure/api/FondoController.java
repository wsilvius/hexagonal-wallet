package com.btg.infrastructure.api;

import com.btg.application.usecase.CancelarFondoUseCase;
import com.btg.application.usecase.ConsultarTransaccionesUseCase;
import com.btg.application.usecase.SuscribirFondoUseCase;
import com.btg.domain.model.FondoTransaccion;
import com.btg.infrastructure.api.dto.CancelacionRequest;
import com.btg.infrastructure.api.dto.SuscripcionRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import static com.btg.infrastructure.api.constants.HttpMessages.*;

@Slf4j
@RestController
@RequestMapping("/api/fondos")
@RequiredArgsConstructor
public class FondoController {

    private final SuscribirFondoUseCase suscribirFondoUseCase;
    private final CancelarFondoUseCase cancelarFondoUseCase;
    private final ConsultarTransaccionesUseCase consultarTransaccionesUseCase;

    @PostMapping("/suscribir")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<FondoTransaccion> suscribir(@RequestBody SuscripcionRequest request) {
        log.info(SUSCRIBIR_INFO, request.getIdCliente(), request.getIdProducto());
        return suscribirFondoUseCase.suscribir(
                request.getIdCliente(),
                request.getIdProducto(),
                request.getMonto(),
                request.getTipoNotificacion(),
                request.getTelefono(),
                request.getEmail()
        );
    }

    @PostMapping("/cancelar")
    public Mono<FondoTransaccion> cancelar(@RequestBody CancelacionRequest request) {
        log.info(CANCELAR_INFO, request.getIdCliente(), request.getIdProducto());
        return cancelarFondoUseCase.cancelar(
                request.getIdCliente(),
                request.getIdProducto()
        );
    }

    @GetMapping("/transacciones/cliente/{idCliente}")
    public Flux<FondoTransaccion> transaccionesPorCliente(@PathVariable Long idCliente) {
        log.info(CONSULTAR_CLIENTE_INFO, idCliente);
        return consultarTransaccionesUseCase.porCliente(idCliente);
    }

    @GetMapping("/transacciones/producto/{idProducto}")
    public Flux<FondoTransaccion> transaccionesPorProducto(@PathVariable Long idProducto) {
        log.info(CONSULTAR_PRODUCTO_INFO, idProducto);
        return consultarTransaccionesUseCase.porProducto(idProducto);
    }
}
