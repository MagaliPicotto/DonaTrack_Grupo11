package com.donatrack.cliente.conexiones;

import java.time.Duration;

/** Conexión concreta para las pruebas: servicio "prueba" contra un {@link ServidorDePrueba}. */
public class ConexionDePrueba extends Conexion {

    public ConexionDePrueba(String urlBase, Duration timeout) {
        super("prueba", urlBase, new FabricaClientes(timeout));
    }

}
