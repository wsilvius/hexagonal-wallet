package com.btg.application.usecase;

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
class SuscribirFondoUseCaseTest {

    @Mock ClienteRepository clienteRepository;
    @Mock ProductoRepository productoRepository;
    @Mock FondoTransaccionRepository fondoTransaccionRepository;
    @Mock NotificacionService notificacionService;

    @InjectMocks SuscribirFondoUseCase useCase;

    private Cliente cliente;
    private Producto producto;
    private FondoTransaccion transaccionSaved;

    @BeforeEach
    void setUp() {
        cliente = Cliente.builder()
                .idCliente(1L).nombre("Juan García")
                .montoInicial(new BigDecimal("500000"))
                .build();
        producto = Producto.builder()
                .idProducto(1L).nombre("FPV_RECAUDADORA")
                .montoMinimo(new BigDecimal("75000")).categoria("FPV")
                .build();
        transaccionSaved = FondoTransaccion.builder()
                .idTransaccion(10L).idCliente(1L).idProducto(1L)
                .tipoMovimiento("APERTURA").monto(new BigDecimal("75000"))
                .tipoNotificacion("SMS").telefono("3001234567")
                .fechaCreacion(LocalDateTime.now())
                .build();
    }

    @Test
    void suscribir_exitoso_con_sms() {
        when(clienteRepository.findById(1L)).thenReturn(Mono.just(cliente));
        when(productoRepository.findById(1L)).thenReturn(Mono.just(producto));
        when(clienteRepository.save(any())).thenReturn(Mono.just(cliente));
        when(fondoTransaccionRepository.save(any())).thenReturn(Mono.just(transaccionSaved));
        when(notificacionService.enviar(anyString(), anyString(), anyString())).thenReturn(Mono.empty());

        StepVerifier.create(useCase.suscribir(1L, 1L, new BigDecimal("75000"), "SMS", "3001234567", null))
                .assertNext(t -> assertThat(t.getIdTransaccion()).isEqualTo(10L))
                .verifyComplete();
    }

    @Test
    void suscribir_exitoso_con_email() {
        when(clienteRepository.findById(1L)).thenReturn(Mono.just(cliente));
        when(productoRepository.findById(1L)).thenReturn(Mono.just(producto));
        when(clienteRepository.save(any())).thenReturn(Mono.just(cliente));
        when(fondoTransaccionRepository.save(any())).thenReturn(Mono.just(transaccionSaved));
        when(notificacionService.enviar(anyString(), anyString(), anyString())).thenReturn(Mono.empty());

        StepVerifier.create(useCase.suscribir(1L, 1L, new BigDecimal("100000"), "EMAIL", null, "juan@test.com"))
                .assertNext(t -> assertThat(t.getIdTransaccion()).isEqualTo(10L))
                .verifyComplete();
    }

    @Test
    void suscribir_lanza_error_cuando_cliente_no_existe() {
        when(clienteRepository.findById(99L)).thenReturn(Mono.empty());
        when(productoRepository.findById(1L)).thenReturn(Mono.just(producto));

        StepVerifier.create(useCase.suscribir(99L, 1L, new BigDecimal("75000"), "SMS", "300", null))
                .expectError(BusinessNotFoundException.class)
                .verify();
    }

    @Test
    void suscribir_lanza_error_cuando_producto_no_existe() {
        when(clienteRepository.findById(1L)).thenReturn(Mono.just(cliente));
        when(productoRepository.findById(99L)).thenReturn(Mono.empty());

        StepVerifier.create(useCase.suscribir(1L, 99L, new BigDecimal("75000"), "SMS", "300", null))
                .expectError(BusinessNotFoundException.class)
                .verify();
    }

    @Test
    void suscribir_lanza_error_cuando_monto_menor_al_minimo() {
        when(clienteRepository.findById(1L)).thenReturn(Mono.just(cliente));
        when(productoRepository.findById(1L)).thenReturn(Mono.just(producto));

        StepVerifier.create(useCase.suscribir(1L, 1L, new BigDecimal("10000"), "SMS", "300", null))
                .expectError(MontoInvalidoException.class)
                .verify();
    }

    @Test
    void suscribir_lanza_error_cuando_saldo_insuficiente() {
        Cliente clientePobre = Cliente.builder()
                .idCliente(1L).nombre("Juan García")
                .montoInicial(new BigDecimal("50000"))
                .build();
        when(clienteRepository.findById(1L)).thenReturn(Mono.just(clientePobre));
        when(productoRepository.findById(1L)).thenReturn(Mono.just(producto));

        StepVerifier.create(useCase.suscribir(1L, 1L, new BigDecimal("75000"), "SMS", "300", null))
                .expectError(SaldoInsuficienteException.class)
                .verify();
    }
}
