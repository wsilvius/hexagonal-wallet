package com.btg.application.usecase;

import com.btg.domain.constants.TipoMovimiento;
import com.btg.domain.constants.TipoNotificacion;
import com.btg.domain.exception.BusinessNotFoundException;
import com.btg.domain.exception.MontoInvalidoException;
import com.btg.domain.exception.SaldoInsuficienteException;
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
import java.math.BigDecimal;
import java.time.LocalDateTime;

import static com.btg.application.usecase.constants.UseCaseMessages.*;

@Slf4j
@RequiredArgsConstructor
public class SuscribirFondoUseCase {

    private final ClienteRepository clienteRepository;
    private final ProductoRepository productoRepository;
    private final FondoTransaccionRepository fondoTransaccionRepository;
    private final NotificacionService notificacionService;

    public Mono<FondoTransaccion> suscribir(Long idCliente, Long idProducto, BigDecimal monto,
                                            String tipoNotificacion, String telefono, String email) {
        log.info(SUSCRIBIR_INFO, idCliente, idProducto);
        return Mono.zip(
                        clienteRepository.findById(idCliente)
                                .switchIfEmpty(Mono.error(new BusinessNotFoundException(idCliente.toString(), CLIENTE_NO_FOUND))),
                        productoRepository.findById(idProducto)
                                .switchIfEmpty(Mono.error(new BusinessNotFoundException(idProducto.toString(), PRODUCTO_NO_FOUND)))
                )
                .flatMap(tuple -> {
                    Cliente cliente = tuple.getT1();
                    Producto producto = tuple.getT2();

                    if (monto.compareTo(producto.getMontoMinimo()) < 0) {
                        log.warn(SUSCRIBIR_MONTO_INVALIDO, idCliente, monto, producto.getMontoMinimo());
                        return Mono.error(new MontoInvalidoException(monto, producto.getMontoMinimo(), producto.getNombre()));
                    }

                    if (cliente.getMontoInicial().compareTo(monto) < 0) {
                        log.warn(SUSCRIBIR_SALDO_INSUFICIENTE, idCliente, producto.getNombre());
                        return Mono.error(new SaldoInsuficienteException(producto.getNombre()));
                    }

                    Cliente clienteActualizado = cliente.descontarMonto(monto);
                    FondoTransaccion transaccion = FondoTransaccion.builder()
                            .idCliente(idCliente)
                            .idProducto(idProducto)
                            .tipoMovimiento(TipoMovimiento.APERTURA)
                            .monto(monto)
                            .tipoNotificacion(tipoNotificacion)
                            .telefono(telefono)
                            .email(email)
                            .fechaCreacion(LocalDateTime.now())
                            .build();

                    String destinatario = TipoNotificacion.SMS_VALUE.equalsIgnoreCase(tipoNotificacion) ? telefono : email;
                    String mensaje = String.format(NOTIFICACION_APERTURA, producto.getNombre(), monto);

                    return clienteRepository.save(clienteActualizado)
                            .doOnNext(c -> log.debug(SUSCRIBIR_CLIENTE_ACTUALIZADO, c.getIdCliente(), c.getMontoInicial()))
                            .flatMap(c -> fondoTransaccionRepository.save(transaccion))
                            .doOnNext(t -> log.info(SUSCRIBIR_OK, t.getIdTransaccion()))
                            .flatMap(t -> notificacionService.enviar(tipoNotificacion, destinatario, mensaje)
                                    .thenReturn(t));
                })
                .doOnError(e -> log.error(SUSCRIBIR_ERROR, idCliente, idProducto, e.getMessage()));
    }
}
