package com.donatrack.autenticacion.admin.service;

import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;

import com.donatrack.autenticacion.admin.dto.AdminResponse;
import com.donatrack.autenticacion.admin.dto.AltaAdminRequest;
import com.donatrack.autenticacion.admin.dto.ModificarAdminRequest;
import com.donatrack.autenticacion.excepciones.ConflictoException;
import com.donatrack.autenticacion.excepciones.NoEncontradoException;
import com.donatrack.autenticacion.keycloak.client.KeycloakAdmin;
import com.donatrack.autenticacion.keycloak.client.dto.NuevoUsuario;
import com.donatrack.autenticacion.usuario.dominio.Rol;
import com.donatrack.autenticacion.usuario.dominio.Usuario;
import com.donatrack.autenticacion.usuario.service.GestorUsuarios;

/** ABML de las personas administradoras. Todo vive en Keycloak: usuarios con el rol ADMIN. */
@Service
public class GestorAdmins {

    private final KeycloakAdmin keycloak;
    private final GestorUsuarios gestorUsuarios;

    public GestorAdmins(KeycloakAdmin keycloak, GestorUsuarios gestorUsuarios) {
        this.keycloak = keycloak;
        this.gestorUsuarios = gestorUsuarios;
    }

    public AdminResponse crear(AltaAdminRequest pedido) {
        String id = gestorUsuarios.crear(
            new NuevoUsuario(pedido.email(), pedido.nombre(), pedido.apellido(), pedido.contrasena()), Rol.ADMIN);
        return AdminResponse.de(admin(id));
    }

    /** Admins activos (sin los dados de baja), ordenados por apellido y nombre. */
    public List<AdminResponse> listar() {
        return keycloak.listarConRol(Rol.ADMIN).stream()
            .filter(Usuario::estaActivo)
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
