package com.donatrack.cliente.publico.api.dto;

import java.io.Serializable;

/** Usuario logueado tal como lo muestran la cabecera y el modal "Mi cuenta". {@code rol}: el de autenticación. */
public record UsuarioSesion(String email, String nombre, String rol) implements Serializable {
}
