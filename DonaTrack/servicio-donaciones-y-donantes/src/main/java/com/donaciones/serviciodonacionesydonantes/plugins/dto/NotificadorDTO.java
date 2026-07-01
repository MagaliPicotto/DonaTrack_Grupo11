package com.donaciones.serviciodonacionesydonantes.plugins.dto;

public class NotificadorDTO {
    String tipoContacto;
    String detalleContacto;
    String mensaje;

    public NotificadorDTO(String tipoContacto, String detalleContacto, String mensaje) {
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
