package com.donaciones.serviciodonacionesydonantes.seguridad;

/** Respuesta de la validación de un token de usuario. Si no está activo, el resto de los campos viene vacío. */
public record ResultadoValidacion(boolean activo, String idUsuario, String email, String rol) {

    public static ResultadoValidacion inactivo() {
        return new ResultadoValidacion(false, null, null, null);
    }
}
