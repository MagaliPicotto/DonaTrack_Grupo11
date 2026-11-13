package com.donatrack.autenticacion.usuario.service;

/** Usuario recién creado con contraseña temporal. La contraseña solo se usa para mandar el mail de bienvenida. */
public record UsuarioCreado(String idUsuario, String email, String contrasenaTemporal) {
}
