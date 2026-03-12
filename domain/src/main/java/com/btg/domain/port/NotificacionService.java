package com.btg.domain.port;

import reactor.core.publisher.Mono;

public interface NotificacionService {
    Mono<Void> enviar(String tipoNotificacion, String destinatario, String mensaje);
}
