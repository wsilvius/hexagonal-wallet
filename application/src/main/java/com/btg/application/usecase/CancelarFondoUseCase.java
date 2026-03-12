package com.btg.application.usecase;

import com.btg.domain.constants.TipoMovimiento;
import com.btg.domain.constants.TipoNotificacion;
import com.btg.domain.exception.BusinessNotFoundException;
import com.btg.domain.model.Cliente;
import com.btg.domain.model.FondoTransaccion;
import com.btg.domain.model.Producto;
import com.btg.domain.port.ClienteRepository;
import com.btg.domain.port.FondoTransaccionRepository;
import com.btg.domain.port.NotificacionService;
import com.btg.domain.port.ProductoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;
import java.time.LocalDateTime;

import static com.btg.application.usecase.constants.UseCaseMessages.*;

@Slf4j
@RequiredArgsConstructor
public class CancelarFondoUseCase {

    private final ClienteRepository clienteRepository;
    private final ProductoRepository productoRepository;
    private final FondoTransaccionRepository fondoTransaccionRepository;
    private final NotificacionService notificacionService;

    public Mono<FondoTransaccion> cancelar(Long idCliente, Long idProducto) {
        log.info(CANCELAR_INFO, idCliente, idProducto);
        return Mono.zip(
                        clienteRepository.findById(idCliente)
                                .switchIfEmpty(Mono.error(new BusinessNotFoundException(idCliente.toString(), CLIENTE_NO_FOUND))),
                        productoRepository.findById(idProducto)
                                .switchIfEmpty(Mono.error(new BusinessNotFoundException(idProducto.toString(), PRODUCTO_NO_FOUND))),
                        fondoTransaccionRepository.findLastAperturaByClienteAndProducto(idCliente, idProducto)
                                .switchIfEmpty(Mono.error(new BusinessNotFoundException(
                                        "idProducto=" + idProducto, CANCELACION_SIN_APERTURA + idCliente + ", ")))
                )
                .flatMap(tuple -> {
                    Cliente cliente = tuple.getT1();
                    Producto producto = tuple.getT2();
                    FondoTransaccion apertura = tuple.getT3();

                    Cliente clienteActualizado = cliente.sumarMonto(apertura.getMonto());
                    FondoTransaccion transaccion = FondoTransaccion.builder()
                            .idCliente(idCliente)
                            .idProducto(idProducto)
                            .tipoMovimiento(TipoMovimiento.CANCELACION)
                            .monto(apertura.getMonto())
                            .tipoNotificacion(apertura.getTipoNotificacion())
                            .telefono(apertura.getTelefono())
                            .email(apertura.getEmail())
                            .fechaCreacion(LocalDateTime.now())
                            .build();

                    String tipoNotificacion = apertura.getTipoNotificacion();
                    String destinatario = TipoNotificacion.SMS_VALUE.equalsIgnoreCase(tipoNotificacion)
                            ? apertura.getTelefono() : apertura.getEmail();
                    String mensaje = String.format(NOTIFICACION_CANCELACION, producto.getNombre(), apertura.getMonto());

                    return clienteRepository.save(clienteActualizado)
                            .doOnNext(c -> log.debug(CANCELAR_CLIENTE_ACTUALIZADO, c.getIdCliente(), c.getMontoInicial()))
                            .flatMap(c -> fondoTransaccionRepository.save(transaccion))
                            .doOnNext(t -> log.info(CANCELAR_OK, t.getIdTransaccion()))
                            .flatMap(t -> notificacionService.enviar(tipoNotificacion, destinatario, mensaje)
                                    .thenReturn(t));
                })
                .doOnError(e -> log.error(CANCELAR_ERROR, idCliente, idProducto, e.getMessage()));
    }
}

