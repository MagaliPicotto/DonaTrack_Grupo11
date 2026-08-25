package com.donatrack.incentivos.notificaciones.client;

import com.donatrack.incentivos.donaciones.dominio.TipoContacto;

public interface ClienteServicioNotificaciones {

    void enviarNotificacion(TipoContacto tipoContacto, String detalleContacto, String mensaje);
}
