package com.donatrack.cliente.conexiones;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Conexión con el servicio de autenticación (AUTH_URL). El servicio todavía no existe: sin URL, cada llamada avisa que no está configurado. */
@Component
public class ConexionAutenticacion extends Conexion {

    public ConexionAutenticacion(FabricaClientes fabrica, @Value("${app.autenticacion.url:}") String url) {
        super("autenticación", url, fabrica);
    }

}
