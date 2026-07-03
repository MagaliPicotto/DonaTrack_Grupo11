package com.notificaciones.servicioNotificaciones.dtos;

public class NotificacionDto {
    private String tipoContacto;
    private String detalleContacto;
    private String mensaje;

    public NotificacionDto() {}

    public NotificacionDto(String tipoContacto, String detalleContacto, String mensaje) {
        this.tipoContacto = tipoContacto;
        this.detalleContacto = detalleContacto;
        this.mensaje = mensaje;
    }

    public String getTipoContacto() {
        return tipoContacto;
    }

    public String getDetalleContacto() {
        return detalleContacto;
    }

    public String getMensaje() {
        return mensaje;
    }
}
