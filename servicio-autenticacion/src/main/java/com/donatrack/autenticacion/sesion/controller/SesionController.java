package com.donatrack.autenticacion.sesion.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.donatrack.autenticacion.seguridad.UsuarioActual;
import com.donatrack.autenticacion.sesion.dto.CambioContrasenaRequest;
import com.donatrack.autenticacion.sesion.dto.LoginRequest;
import com.donatrack.autenticacion.sesion.dto.RecuperacionRequest;
import com.donatrack.autenticacion.sesion.dto.RefreshRequest;
import com.donatrack.autenticacion.sesion.dto.SesionResponse;
import com.donatrack.autenticacion.sesion.dto.UsuarioActualResponse;
import com.donatrack.autenticacion.sesion.service.GestorSesiones;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;

/** Login con email y contraseña y manejo de la sesión del usuario. */
@RestController
public class SesionController {

    /** Cualquier usuario logueado (no un servicio con el token interno). */
    private static final String USUARIO = "hasAnyRole('ADMIN','DONANTE','ENTIDAD_BENEFICIARIA','CHOFER')";

    private final GestorSesiones gestorSesiones;

    public SesionController(GestorSesiones gestorSesiones) {
        this.gestorSesiones = gestorSesiones;
    }

    @Operation(summary = "Iniciar sesión", description = "401 si el email o la contraseña son incorrectos o el usuario "
        + "está dado de baja. Si debeCambiarContrasena es true, hay que cambiarla antes de seguir.")
    @PostMapping("/login")
    public SesionResponse login(@Valid @RequestBody LoginRequest pedido) {
        return gestorSesiones.login(pedido.email(), pedido.contrasena());
    }

    @Operation(summary = "Renovar los tokens", description = "401 si el refresh token venció o la sesión se cerró.")
    @PostMapping("/refresh")
    public SesionResponse refrescar(@Valid @RequestBody RefreshRequest pedido) {
        return gestorSesiones.refrescar(pedido.refreshToken());
    }

    @Operation(summary = "Cerrar sesión", description = "Revoca la sesión en Keycloak: el access token deja de ser "
        + "válido en todos los servicios en el momento.")
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(USUARIO)
    public void logout(@Valid @RequestBody RefreshRequest pedido) {
        gestorSesiones.logout(UsuarioActual.obtener(), pedido.refreshToken());
    }

    @Operation(summary = "Datos del usuario logueado")
    @GetMapping("/me")
    @PreAuthorize(USUARIO)
    public UsuarioActualResponse yo() {
        return UsuarioActualResponse.de(gestorSesiones.usuario(UsuarioActual.obtener().idUsuario()));
    }

    @Operation(summary = "Cambiar la contraseña", description = "401 si la contraseña actual es incorrecta.")
    @PostMapping("/contrasena/cambio")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(USUARIO)
    public void cambiarContrasena(@Valid @RequestBody CambioContrasenaRequest pedido) {
        gestorSesiones.cambiarContrasena(UsuarioActual.obtener(), pedido.contrasenaActual(), pedido.contrasenaNueva());
    }

    @Operation(summary = "Olvidé mi contraseña", description = "Si el email tiene un usuario activo, le llega por mail "
        + "una contraseña temporal. Siempre responde 202, exista o no el email.")
    @PostMapping("/contrasena/recuperacion")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void recuperarContrasena(@Valid @RequestBody RecuperacionRequest pedido) {
        gestorSesiones.recuperarContrasena(pedido.email());
    }
}
