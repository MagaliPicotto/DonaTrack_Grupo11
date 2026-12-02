package com.donatrack.cliente.seguridad;

import java.io.Serializable;
import java.util.UUID;

/**
 * Usuario logueado en el front (principal de Spring Security, vive en la sesión del servidor). Guarda sus tokens,
 * que se renuevan solos cuando están por vencer, y los ids de su persona en donaciones para armar las URLs de las APIs.
 */
public class UsuarioWeb implements Serializable {

    /** Rol de quien entró con Google por primera vez y todavía no completó sus datos (no tiene rol en Keycloak). */
    public static final String REGISTRO_PENDIENTE = "REGISTRO_PENDIENTE";

    private final String idUsuario;
    private final String email;
    private final String nombre;
    private final String rol;
    private final UUID idPersona;
    private final UUID idEntidad;
    private volatile boolean debeCambiarContrasena;
    private volatile TokensSesion tokens;

    public UsuarioWeb(String idUsuario, String email, String rol, UUID idPersona, UUID idEntidad,
            boolean debeCambiarContrasena, TokensSesion tokens) {
        this(idUsuario, email, null, rol, idPersona, idEntidad, debeCambiarContrasena, tokens);
    }

    public UsuarioWeb(String idUsuario, String email, String nombre, String rol, UUID idPersona, UUID idEntidad,
            boolean debeCambiarContrasena, TokensSesion tokens) {
        this.idUsuario = idUsuario;
        this.email = email;
        this.nombre = nombre;
        this.rol = rol;
        this.idPersona = idPersona;
        this.idEntidad = idEntidad;
        this.debeCambiarContrasena = debeCambiarContrasena;
        this.tokens = tokens;
    }

    public String getIdUsuario() { return idUsuario; }
    public String getEmail() { return email; }
    /** Nombre para mostrar; si autenticación no lo tiene, el email. */
    public String getNombre() { return nombre == null || nombre.isBlank() ? email : nombre; }
    public String getRol() { return rol; }
    /** Id del donante (igual al de su persona) o null si no es donante. */
    public UUID getIdPersona() { return idPersona; }
    /** Id de la entidad beneficiaria o null si no es una entidad. */
    public UUID getIdEntidad() { return idEntidad; }
    public boolean isDebeCambiarContrasena() { return debeCambiarContrasena; }
    public TokensSesion getTokens() { return tokens; }

    public void actualizarTokens(TokensSesion tokens) {
        this.tokens = tokens;
    }

    public void contrasenaCambiada() {
        this.debeCambiarContrasena = false;
    }

    public boolean tieneRol(String rol) {
        return rol != null && rol.equals(this.rol);
    }
}
