package com.btg.application.usecase;

import com.btg.domain.exception.BusinessNotFoundException;
import com.btg.domain.model.Cliente;
import com.btg.domain.model.FondoTransaccion;
import com.btg.domain.model.Producto;
import com.btg.domain.port.ClienteRepository;
import com.btg.domain.port.FondoTransaccionRepository;
import com.btg.domain.port.NotificacionService;
import com.btg.domain.port.ProductoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CancelarFondoUseCaseTest {

    @Mock ClienteRepository clienteRepository;
    @Mock ProductoRepository productoRepository;
    @Mock FondoTransaccionRepository fondoTransaccionRepository;
    @Mock NotificacionService notificacionService;

    @InjectMocks CancelarFondoUseCase useCase;

    private Cliente cliente;
    private Producto producto;
    private FondoTransaccion apertura;
    private FondoTransaccion cancelacion;

    @BeforeEach
    void setUp() {
        cliente = Cliente.builder()
                .idCliente(1L).nombre("Juan García")
                .montoInicial(new BigDecimal("425000"))
                .build();
        producto = Producto.builder()
                .idProducto(1L).nombre("FPV_RECAUDADORA")
                .montoMinimo(new BigDecimal("75000")).categoria("FPV")
                .build();
        apertura = FondoTransaccion.builder()
                .idTransaccion(5L).idCliente(1L).idProducto(1L)
                .tipoMovimiento("APERTURA").monto(new BigDecimal("75000"))
                .tipoNotificacion("SMS").telefono("3001234567")
                .fechaCreacion(LocalDateTime.now().minusDays(1))
                .build();
        cancelacion = FondoTransaccion.builder()
                .idTransaccion(20L).idCliente(1L).idProducto(1L)
                .tipoMovimiento("CANCELACION").monto(new BigDecimal("75000"))
                .tipoNotificacion("SMS").telefono("3001234567")
                .fechaCreacion(LocalDateTime.now())
                .build();
    }

    @Test
    void cancelar_exitoso_recupera_notificacion_de_apertura() {
        when(clienteRepository.findById(1L)).thenReturn(Mono.just(cliente));
        when(productoRepository.findById(1L)).thenReturn(Mono.just(producto));
        when(fondoTransaccionRepository.findLastAperturaByClienteAndProducto(1L, 1L)).thenReturn(Mono.just(apertura));
        when(clienteRepository.save(any())).thenReturn(Mono.just(cliente));
        when(fondoTransaccionRepository.save(any())).thenReturn(Mono.just(cancelacion));
        when(notificacionService.enviar(anyString(), anyString(), anyString())).thenReturn(Mono.empty());

        StepVerifier.create(useCase.cancelar(1L, 1L))
                .assertNext(t -> {
                    assertThat(t.getIdTransaccion()).isEqualTo(20L);
                    assertThat(t.getTipoMovimiento()).isEqualTo("CANCELACION");
                })
                .verifyComplete();
    }

    @Test
    void cancelar_exitoso_con_email() {
        FondoTransaccion aperturaEmail = FondoTransaccion.builder()
                .idTransaccion(5L).idCliente(1L).idProducto(1L)
                .tipoMovimiento("APERTURA").monto(new BigDecimal("75000"))
                .tipoNotificacion("EMAIL").telefono(null).email("juan@test.com")
                .fechaCreacion(LocalDateTime.now().minusDays(1))
                .build();
        when(clienteRepository.findById(1L)).thenReturn(Mono.just(cliente));
        when(productoRepository.findById(1L)).thenReturn(Mono.just(producto));
        when(fondoTransaccionRepository.findLastAperturaByClienteAndProducto(1L, 1L)).thenReturn(Mono.just(aperturaEmail));
        when(clienteRepository.save(any())).thenReturn(Mono.just(cliente));
        when(fondoTransaccionRepository.save(any())).thenReturn(Mono.just(cancelacion));
        when(notificacionService.enviar(anyString(), anyString(), anyString())).thenReturn(Mono.empty());

        StepVerifier.create(useCase.cancelar(1L, 1L))
                .assertNext(t -> assertThat(t.getIdTransaccion()).isEqualTo(20L))
                .verifyComplete();
    }

    @Test
    void cancelar_lanza_error_cuando_cliente_no_existe() {
        when(clienteRepository.findById(99L)).thenReturn(Mono.empty());
        when(productoRepository.findById(1L)).thenReturn(Mono.just(producto));
        when(fondoTransaccionRepository.findLastAperturaByClienteAndProducto(99L, 1L)).thenReturn(Mono.just(apertura));

        StepVerifier.create(useCase.cancelar(99L, 1L))
                .expectError(BusinessNotFoundException.class)
                .verify();
    }

    @Test
    void cancelar_lanza_error_cuando_no_existe_apertura_previa() {
        when(clienteRepository.findById(1L)).thenReturn(Mono.just(cliente));
        when(productoRepository.findById(1L)).thenReturn(Mono.just(producto));
        when(fondoTransaccionRepository.findLastAperturaByClienteAndProducto(1L, 1L)).thenReturn(Mono.empty());

        StepVerifier.create(useCase.cancelar(1L, 1L))
                .expectError(BusinessNotFoundException.class)
                .verify();
    }

    @Test
    void cancelar_lanza_error_cuando_producto_no_existe() {
        when(clienteRepository.findById(1L)).thenReturn(Mono.just(cliente));
        when(productoRepository.findById(99L)).thenReturn(Mono.empty());
        when(fondoTransaccionRepository.findLastAperturaByClienteAndProducto(1L, 99L)).thenReturn(Mono.just(apertura));

        StepVerifier.create(useCase.cancelar(1L, 99L))
                .expectError(BusinessNotFoundException.class)
                .verify();
    }
}
