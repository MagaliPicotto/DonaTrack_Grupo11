package com.notificaciones.servicioNotificaciones.models;

public class Notificacion {
    private Destinatario destinatario;
    private String mensaje;
    private EstadoNotificacion estado;

    public Notificacion(Long idDestinatario, String mensaje) {
        // Aca deberia ir la logica para obtener los datos del destinatario
        // Por ahora voy a hardcodearlo
        Contacto contacto = new Contacto(TipoContacto.WHATSAPP, "12345678" );
        Destinatario dest = new Destinatario(
            idDestinatario, "Juan", "Perez", contacto
        );

        this.destinatario = dest;
        this.mensaje = mensaje;
        this.estado = EstadoNotificacion.PENDIENTE;
    }

    //Getters and Setters
    public Destinatario getDestinatario() {
        return destinatario;
    }

    public void setDestinatario(Destinatario destinatario) {
        this.destinatario = destinatario;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public EstadoNotificacion getEstado() {
        return estado;
    }

    public void setEstado(EstadoNotificacion estado) {
        this.estado = estado;
    }
}
