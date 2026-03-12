package com.btg.infrastructure.config;

import com.btg.application.usecase.CancelarFondoUseCase;
import com.btg.application.usecase.ConsultarTransaccionesUseCase;
import com.btg.application.usecase.SuscribirFondoUseCase;
import com.btg.domain.port.ClienteRepository;
import com.btg.domain.port.NotificacionService;
import com.btg.domain.port.FondoTransaccionRepository;
import com.btg.domain.port.ProductoRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BeanConfiguration {

    @Bean
    public SuscribirFondoUseCase suscribirFondoUseCase(ClienteRepository clienteRepository,
                                                        ProductoRepository productoRepository,
                                                        FondoTransaccionRepository fondoTransaccionRepository,
                                                        NotificacionService notificacionService) {
        return new SuscribirFondoUseCase(clienteRepository, productoRepository, fondoTransaccionRepository, notificacionService);
    }

    @Bean
    public CancelarFondoUseCase cancelarFondoUseCase(ClienteRepository clienteRepository,
                                                      ProductoRepository productoRepository,
                                                      FondoTransaccionRepository fondoTransaccionRepository,
                                                      NotificacionService notificacionService) {
        return new CancelarFondoUseCase(clienteRepository, productoRepository, fondoTransaccionRepository, notificacionService);
    }

    @Bean
    public ConsultarTransaccionesUseCase consultarTransaccionesUseCase(FondoTransaccionRepository fondoTransaccionRepository) {
        return new ConsultarTransaccionesUseCase(fondoTransaccionRepository);
    }
}

