package com.btg.infrastructure.notification;

import com.btg.domain.constants.TipoNotificacion;
import com.btg.domain.port.NotificacionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import static com.btg.infrastructure.notification.constants.NotificacionMessages.*;

@Slf4j
@Component
public class NotificacionServiceMock implements NotificacionService {

    @Override
    public Mono<Void> enviar(String tipoNotificacion, String destinatario, String mensaje) {
        return Mono.fromRunnable(() -> {
            if (TipoNotificacion.SMS.equalsIgnoreCase(tipoNotificacion)) {
                log.info(SMS_ENVIADO, destinatario, mensaje);
            } else if (TipoNotificacion.EMAIL.equalsIgnoreCase(tipoNotificacion)) {
                log.info(EMAIL_ENVIADO, destinatario, mensaje);
            } else {
                log.warn(TIPO_DESCONOCIDO, tipoNotificacion, destinatario);
            }
        });
    }
}
