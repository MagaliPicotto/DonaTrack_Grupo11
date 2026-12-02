package com.donatrack.autenticacion.admin.service;

import java.util.Comparator;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.donatrack.autenticacion.admin.dto.AdminResponse;
import com.donatrack.autenticacion.admin.dto.AltaAdminRequest;
import com.donatrack.autenticacion.admin.dto.ModificarAdminRequest;
import com.donatrack.autenticacion.excepciones.ConflictoException;
import com.donatrack.autenticacion.excepciones.NoEncontradoException;
import com.donatrack.autenticacion.keycloak.client.KeycloakAdmin;
import com.donatrack.autenticacion.keycloak.client.dto.NuevoUsuario;
import com.donatrack.autenticacion.notificaciones.PublicadorNotificaciones;
import com.donatrack.autenticacion.usuario.service.UsuarioCreado;
import com.donatrack.autenticacion.usuario.dominio.Rol;
import com.donatrack.autenticacion.usuario.dominio.Usuario;
import com.donatrack.autenticacion.usuario.service.GestorUsuarios;

/** ABML de las personas administradoras. Todo vive en Keycloak: usuarios con el rol ADMIN. */
@Service
public class GestorAdmins {

    private static final Logger log = LoggerFactory.getLogger(GestorAdmins.class);

    private final KeycloakAdmin keycloak;
    private final GestorUsuarios gestorUsuarios;
    private final PublicadorNotificaciones notificaciones;

    public GestorAdmins(KeycloakAdmin keycloak, GestorUsuarios gestorUsuarios, PublicadorNotificaciones notificaciones) {
        this.keycloak = keycloak;
        this.gestorUsuarios = gestorUsuarios;
        this.notificaciones = notificaciones;
    }

    /**
     * Sin contraseña (lo habitual): se genera una temporal y le llega por mail, como a los choferes; al entrar la tiene
     * que cambiar. Con contraseña se usa esa (se mantiene para quien ya la mandaba).
     */
    public AdminResponse crear(AltaAdminRequest pedido) {
        if (pedido.contrasena() == null || pedido.contrasena().isBlank()) {
            UsuarioCreado creado = gestorUsuarios.crearConContrasenaTemporal(
                pedido.email(), pedido.nombre(), pedido.apellido(), Rol.ADMIN);
            notificaciones.enviarBienvenida(creado.email(), creado.contrasenaTemporal());
            log.info("Alta de admin {} con contraseña temporal", creado.idUsuario());
            return AdminResponse.de(admin(creado.idUsuario()));
        }
        String id = gestorUsuarios.crear(
            new NuevoUsuario(pedido.email(), pedido.nombre(), pedido.apellido(), pedido.contrasena()), Rol.ADMIN);
        log.info("Alta de admin {}", id);
        return AdminResponse.de(admin(id));
    }

    /** Admins activos (sin los dados de baja), ordenados por apellido y nombre. */
    public List<AdminResponse> listar() {
        return listar(false);
    }

    /** bajas: false = activos, true = dados de baja. Ordenados por apellido y nombre. */
    public List<AdminResponse> listar(boolean bajas) {
        return keycloak.listarConRol(Rol.ADMIN).stream()
            .filter(u -> u.estaActivo() != bajas)
            .sorted(Comparator.comparing((Usuario u) -> textoOVacio(u.getApellido()))
                .thenComparing(u -> textoOVacio(u.getNombre())))
            .map(AdminResponse::de)
            .toList();
    }

    /** Detalle de un admin (también si está dado de baja). 404 si no existe o no es admin. */
    public AdminResponse obtener(String id) {
        return AdminResponse.de(admin(id));
    }

    public AdminResponse modificar(String id, ModificarAdminRequest pedido) {
        if (!admin(id).estaActivo()) {
            throw new ConflictoException("El admin " + id + " está dado de baja.");
        }
        keycloak.actualizarDatos(id, pedido.email(), pedido.nombre(), pedido.apellido());
        log.info("Admin {} modificado", id);
        return AdminResponse.de(admin(id));
    }

    /** Deshace la baja: vuelve a habilitar el usuario (entra con su contraseña de siempre). 409 si no estaba de baja. */
    public AdminResponse reactivar(String id) {
        if (admin(id).estaActivo()) {
            throw new ConflictoException("El admin " + id + " no está dado de baja.");
        }
        keycloak.habilitar(id);
        log.info("Admin {} reactivado", id);
        return AdminResponse.de(admin(id));
    }

    /** Baja lógica: deshabilita el usuario en Keycloak (ya no puede iniciar sesión). */
    public void darDeBaja(String id) {
        if (!admin(id).estaActivo()) {
            throw new ConflictoException("El admin " + id + " ya está dado de baja.");
        }
        long activos = keycloak.listarConRol(Rol.ADMIN).stream().filter(Usuario::estaActivo).count();
        if (activos <= 1) {
            throw new ConflictoException("No se puede dar de baja al último admin activo.");
        }
        keycloak.darDeBaja(id);
        log.info("Admin {} dado de baja", id);
    }

    private Usuario admin(String id) {
        return keycloak.buscar(id)
            .filter(Usuario::esAdmin)
            .orElseThrow(() -> new NoEncontradoException("No existe el admin " + id));
    }

    private static String textoOVacio(String texto) {
        return texto == null ? "" : texto;
    }
}
