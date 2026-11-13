package com.donatrack.autenticacion.sesion.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.donatrack.autenticacion.excepciones.AccesoDenegadoException;
import com.donatrack.autenticacion.excepciones.CredencialesInvalidasException;
import com.donatrack.autenticacion.excepciones.NoEncontradoException;
import com.donatrack.autenticacion.keycloak.client.KeycloakAdmin;
import com.donatrack.autenticacion.keycloak.client.KeycloakOidc;
import com.donatrack.autenticacion.keycloak.client.dto.TokensKeycloak;
import com.donatrack.autenticacion.keycloak.jwt.ContenidoJwt;
import com.donatrack.autenticacion.notificaciones.PublicadorNotificaciones;
import com.donatrack.autenticacion.autorizacion.models.UsuarioLogueado;
import com.donatrack.autenticacion.sesion.dto.SesionResponse;
import com.donatrack.autenticacion.usuario.dominio.Usuario;
import com.donatrack.autenticacion.usuario.service.GeneradorContrasenas;

/** Sesiones de usuario: login, refresh, logout, datos del usuario logueado y contraseñas. */
@Service
public class GestorSesiones {

    private static final Logger log = LoggerFactory.getLogger(GestorSesiones.class);

    private final KeycloakOidc oidc;
    private final KeycloakAdmin admin;
    private final GeneradorContrasenas generadorContrasenas;
    private final PublicadorNotificaciones notificaciones;

    public GestorSesiones(KeycloakOidc oidc, KeycloakAdmin admin, GeneradorContrasenas generadorContrasenas,
            PublicadorNotificaciones notificaciones) {
        this.oidc = oidc;
        this.admin = admin;
        this.generadorContrasenas = generadorContrasenas;
        this.notificaciones = notificaciones;
    }

    public SesionResponse login(String email, String contrasena) {
        return sesion(oidc.login(email, contrasena));
    }

    public SesionResponse refrescar(String refreshToken) {
        return sesion(oidc.refrescar(refreshToken));
    }

    /** Cierra la sesión del refresh token, que tiene que ser del mismo usuario que hace el pedido. */
    public void logout(UsuarioLogueado usuario, String refreshToken) {
        String duenio;
        try {
            duenio = ContenidoJwt.sujeto(refreshToken);
        } catch (IllegalArgumentException e) {
            throw new CredencialesInvalidasException("El refresh token es inválido.");
        }
        if (!usuario.getIdUsuario().equals(duenio)) {
            throw new AccesoDenegadoException("El refresh token no corresponde al usuario autenticado.");
        }
        oidc.logout(refreshToken);
    }

    public Usuario usuario(String idUsuario) {
        return admin.buscar(idUsuario)
            .orElseThrow(() -> new NoEncontradoException("No existe el usuario " + idUsuario));
    }

    /**
     * Cambia la contraseña verificando antes la actual (con un login que se cierra enseguida) y quita la marca de
     * contraseña temporal.
     */
    public void cambiarContrasena(UsuarioLogueado usuario, String actual, String nueva) {
        if (actual.equals(nueva)) {
            throw new IllegalArgumentException("La contraseña nueva tiene que ser distinta de la actual.");
        }
        TokensKeycloak verificacion;
        try {
            verificacion = oidc.login(usuario.getEmail(), actual);
        } catch (CredencialesInvalidasException e) {
            throw new CredencialesInvalidasException("La contraseña actual es incorrecta.");
        }
        cerrarSinFallar(verificacion.refreshToken());
        admin.cambiarContrasena(usuario.getIdUsuario(), nueva);
        admin.marcarCambioDeContrasena(usuario.getIdUsuario(), false);
    }

    /**
     * Olvidé mi contraseña: si el email es de un usuario habilitado, le genera una contraseña temporal, lo marca para
     * que la cambie y se la manda por mail. No informa si el email existe (para no revelar quién tiene cuenta).
     */
    public void recuperarContrasena(String email) {
        admin.buscarPorEmail(email)
            .filter(Usuario::estaActivo)
            .ifPresentOrElse(usuario -> {
                String temporal = generadorContrasenas.generar();
                admin.cambiarContrasena(usuario.getId(), temporal);
                admin.marcarCambioDeContrasena(usuario.getId(), true);
                notificaciones.enviarRecuperacion(usuario.getEmail(), temporal);
            }, () -> log.info("Pedido de recuperación para un email sin usuario activo"));
    }

    private SesionResponse sesion(TokensKeycloak tokens) {
        String idUsuario = ContenidoJwt.sujeto(tokens.accessToken());
        Usuario usuario = usuario(idUsuario);
        return new SesionResponse(tokens.accessToken(), tokens.refreshToken(), tokens.expiraEn(),
            tokens.refreshExpiraEn(), usuario.getId(), usuario.getEmail(),
            usuario.getRol() == null ? null : usuario.getRol().name(), usuario.debeCambiarContrasena());
    }

    private void cerrarSinFallar(String refreshToken) {
        try {
            oidc.logout(refreshToken);
        } catch (RuntimeException e) {
            log.warn("No se pudo cerrar la sesión de verificación de contraseña: {}", e.getMessage());
        }
    }
}
