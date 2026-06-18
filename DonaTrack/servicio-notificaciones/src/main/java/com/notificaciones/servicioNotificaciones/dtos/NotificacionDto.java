package com.notificaciones.servicioNotificaciones.dtos;

public class NotificacionDto {
    private Long idDestinatario;
    private String mensaje;

    public NotificacionDto() {}

    public NotificacionDto(Long idDestinatario, String mensaje) {
        this.idDestinatario = idDestinatario;
        this.mensaje = mensaje;
    }

    public Long getIdDestinatario() {
        return idDestinatario;
    }

    public String getMensaje() {
        return mensaje;
    }
}
