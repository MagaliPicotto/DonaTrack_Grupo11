package com.donatrack.cliente.conexiones;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Conexión con el broker de integración de logística (BROKER_URL). */
@Component
public class ConexionBroker extends Conexion {

    public ConexionBroker(FabricaClientes fabrica, @Value("${app.broker.url}") String url) {
        super("broker", url, fabrica);
    }

}
