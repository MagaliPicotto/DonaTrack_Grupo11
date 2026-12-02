package com.donatrack.autenticacion.sesion.controller;

import org.springframework.http.HttpStatus;
import com.donatrack.autenticacion.autorizacion.anotaciones.Roles;
import com.donatrack.autenticacion.autorizacion.models.Rol;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.donatrack.autenticacion.autorizacion.services.GestorUsuarioActual;
import com.donatrack.autenticacion.autorizacion.anotaciones.Publico;
import com.donatrack.autenticacion.sesion.dto.CambioContrasenaRequest;
import com.donatrack.autenticacion.sesion.dto.LoginGoogleRequest;
import com.donatrack.autenticacion.sesion.dto.LoginRequest;
import com.donatrack.autenticacion.sesion.dto.RecuperacionRequest;
import com.donatrack.autenticacion.sesion.dto.RefreshRequest;
import com.donatrack.autenticacion.sesion.dto.RestablecimientoRequest;
import com.donatrack.autenticacion.sesion.dto.SesionResponse;
import com.donatrack.autenticacion.sesion.dto.UrlInicioResponse;
import com.donatrack.autenticacion.sesion.dto.UsuarioActualResponse;
import com.donatrack.autenticacion.sesion.service.GestorSesiones;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;

/** Login con email y contraseña y manejo de la sesión del usuario. */
@RestController
public class SesionController {

    /** Cualquier usuario logueado (no un servicio con el token interno). */

    private final GestorSesiones gestorSesiones;
    private final GestorUsuarioActual usuarioActual;

    public SesionController(GestorSesiones gestorSesiones, GestorUsuarioActual usuarioActual) {
        this.gestorSesiones = gestorSesiones;
        this.usuarioActual = usuarioActual;
    }

    @Operation(summary = "Iniciar sesión", description = "401 si el email o la contraseña son incorrectos o el usuario "
        + "está dado de baja. Si debeCambiarContrasena es true, hay que cambiarla antes de seguir.")
    @Publico
    @PostMapping("/login")
    public SesionResponse login(@Valid @RequestBody LoginRequest pedido) {
        return gestorSesiones.login(pedido.email(), pedido.contrasena());
    }

    @Operation(summary = "Dirección para iniciar sesión con Google",
        description = "El front manda ahí el navegador. Keycloak lo pasa a Google y lo devuelve a redirectUri con un "
            + "código de un solo uso y el mismo state. 404 si Google no está configurado.")
    @Publico
    @GetMapping("/login/google/url")
    public UrlInicioResponse urlInicioConGoogle(@RequestParam String redirectUri, @RequestParam String state) {
        return new UrlInicioResponse(gestorSesiones.urlInicioConGoogle(redirectUri, state));
    }

    @Operation(summary = "Iniciar sesión con Google",
        description = "Cambia el código de la vuelta de Google por los tokens. Si rol es null, el usuario entró por "
            + "primera vez y tiene que completar su registro (donaciones: /registro/completar). 401 si el código es "
            + "inválido, venció o ya se usó.")
    @Publico
    @PostMapping("/login/google")
    public SesionResponse loginConGoogle(@Valid @RequestBody LoginGoogleRequest pedido) {
        return gestorSesiones.loginConGoogle(pedido.codigo(), pedido.redirectUri());
    }

    @Operation(summary = "Renovar los tokens", description = "401 si el refresh token venció o la sesión se cerró.")
    @Publico
    @PostMapping("/refresh")
    public SesionResponse refrescar(@Valid @RequestBody RefreshRequest pedido) {
        return gestorSesiones.refrescar(pedido.refreshToken());
    }

    @Operation(summary = "Cerrar sesión", description = "Revoca la sesión en Keycloak: el access token deja de ser "
        + "válido en todos los servicios en el momento.")
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Roles({Rol.ADMIN, Rol.DONANTE, Rol.ENTIDAD_BENEFICIARIA, Rol.CHOFER, Rol.REGISTRO_PENDIENTE})
    public void logout(@Valid @RequestBody RefreshRequest pedido) {
        gestorSesiones.logout(usuarioActual.obtener(), pedido.refreshToken());
    }

    @Operation(summary = "Datos del usuario logueado")
    @GetMapping("/me")
    @Roles({Rol.ADMIN, Rol.DONANTE, Rol.ENTIDAD_BENEFICIARIA, Rol.CHOFER, Rol.REGISTRO_PENDIENTE})
    public UsuarioActualResponse yo() {
        return UsuarioActualResponse.de(gestorSesiones.usuario(usuarioActual.obtener().getIdUsuario()));
    }

    @Operation(summary = "Cambiar la contraseña", description = "401 si la contraseña actual es incorrecta.")
    @PostMapping("/contrasena/cambio")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Roles({Rol.ADMIN, Rol.DONANTE, Rol.ENTIDAD_BENEFICIARIA, Rol.CHOFER})
    public void cambiarContrasena(@Valid @RequestBody CambioContrasenaRequest pedido) {
        gestorSesiones.cambiarContrasena(usuarioActual.obtener(), pedido.contrasenaActual(), pedido.contrasenaNueva());
    }

    @Operation(summary = "Olvidé mi contraseña", description = "Si el email tiene un usuario activo, le llega por mail "
        + "un link (vence y sirve una sola vez) para elegir una contraseña nueva; la actual no cambia hasta usarlo. "
        + "Siempre responde 202, exista o no el email.")
    @Publico
    @PostMapping("/contrasena/recuperacion")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void recuperarContrasena(@Valid @RequestBody RecuperacionRequest pedido) {
        gestorSesiones.recuperarContrasena(pedido.email());
    }

    @Operation(summary = "Restablecer la contraseña", description = "Con el token del link de recuperación. "
        + "400 si el token es inválido, venció o ya se usó.")
    @Publico
    @PostMapping("/contrasena/restablecimiento")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void restablecerContrasena(@Valid @RequestBody RestablecimientoRequest pedido) {
        gestorSesiones.restablecerContrasena(pedido.token(), pedido.contrasenaNueva());
    }
}
