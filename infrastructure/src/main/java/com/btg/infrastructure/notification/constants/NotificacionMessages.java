package com.btg.infrastructure.notification.constants;

public final class NotificacionMessages {

    public static final String SMS_ENVIADO      = "[NOTIFICACION-SMS] Enviando SMS a: {} | Mensaje: {}";
    public static final String EMAIL_ENVIADO    = "[NOTIFICACION-EMAIL] Enviando Email a: {} | Mensaje: {}";
    public static final String TIPO_DESCONOCIDO = "[NOTIFICACION] Tipo desconocido '{}' para destinatario: {}";

    public static final String MSG_APERTURA     = "Se ha suscrito exitosamente al fondo {}. Monto vinculado: ${}";
    public static final String MSG_CANCELACION  = "Se ha cancelado su suscripcion al fondo {}. Monto devuelto: ${}";

    private NotificacionMessages() {}
}
