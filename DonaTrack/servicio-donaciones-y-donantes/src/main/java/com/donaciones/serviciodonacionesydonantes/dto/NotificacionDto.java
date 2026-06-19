package com.donaciones.serviciodonacionesydonantes.dto;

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

    public void setIdDestinatario(Long idDestinatario) {
        this.idDestinatario = idDestinatario;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }
}
