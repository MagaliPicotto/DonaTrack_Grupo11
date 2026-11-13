package com.donatrack.cliente.publico.api.mock;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import com.donatrack.cliente.publico.api.AccesoApi;
import com.donatrack.cliente.publico.api.dto.UsuarioDemo;

/**
 * Mock de AccesoApi con los usuarios de demostración del boceto de login.
 * Aceptan cualquier contraseña no vacía. Se reemplaza por Keycloak.
 */
@Component
@Profile("!api")
public class AccesoApiMock implements AccesoApi {

    static final List<UsuarioDemo> USUARIOS = List.of(
            new UsuarioDemo("ana.perez@mail.com", "Ana Pérez", "DONANTE"),
            new UsuarioDemo("direccion@escuelarural10.edu.ar", "Escuela Rural N°10", "ENTIDAD"),
            new UsuarioDemo("marcos.gil@donatrack.org", "Marcos Gil", "ADMIN"),
            new UsuarioDemo("julian.romero@donatrack.org", "Julián Romero", "CHOFER"));

    @Override
    public Optional<UsuarioDemo> autenticar(String email, String contrasena) {
        if (email == null || contrasena == null || contrasena.isBlank()) {
            return Optional.empty();
        }
        String buscado = email.trim().toLowerCase(Locale.ROOT);
        return USUARIOS.stream().filter(u -> u.email().equals(buscado)).findFirst();
    }

    @Override
    public void solicitarRecuperacion(String email) {
        // Sin envío real: el servicio de autenticación mandará el enlace de restablecimiento.
    }

}
