package com.donatrack.cliente.conexiones;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Conexión con el servicio de incentivos (INCENTIVOS_URL). */
@Component
public class ConexionIncentivos extends Conexion {

    public ConexionIncentivos(FabricaClientes fabrica, @Value("${app.incentivos.url}") String url) {
        super("incentivos", url, fabrica);
    }

}
