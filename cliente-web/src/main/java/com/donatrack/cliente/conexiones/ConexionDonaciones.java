package com.donatrack.cliente.conexiones;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Conexión con el servicio de donaciones y donantes (DONACIONES_URL). */
@Component
public class ConexionDonaciones extends Conexion {

    public ConexionDonaciones(FabricaClientes fabrica, @Value("${app.donaciones.url}") String url) {
        super("donaciones", url, fabrica);
    }

}
