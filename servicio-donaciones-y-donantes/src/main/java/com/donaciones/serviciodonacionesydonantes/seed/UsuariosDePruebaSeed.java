package com.donaciones.serviciodonacionesydonantes.seed;

import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.donaciones.serviciodonacionesydonantes.persona.models.Persona;
import com.donaciones.serviciodonacionesydonantes.persona.repositories.PersonaRepository;
import com.donaciones.serviciodonacionesydonantes.persona.services.GestorPersonas;
import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.ClienteAutenticacion;
import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.dto.AltaUsuarioLote;
import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.dto.ResultadoAltaLote;

/**
 * Seed: vincula los usuarios de prueba del realm de Keycloak (keycloak/donatrack-realm.json) con las personas de
 * ejemplo que tienen su mismo email, para poder entrar al front como donante o como entidad y ver datos:
 * <ul>
 *   <li>donante@donatrack.com → Ana Pérez (donante)</li>
 *   <li>entidad@donatrack.com → Comedor Los Amigos (entidad beneficiaria)</li>
 * </ul>
 * Usa el mismo alta en lote que la importación por CSV: es idempotente por email, así que devuelve el usuario que ya
 * existe en Keycloak (con su contraseña del realm) sin crear otro. Autenticación puede tardar minutos en estar lista
 * (espera a Keycloak), así que reintenta en segundo plano.
 */
@Component
public class UsuariosDePruebaSeed {

    private static final Logger log = LoggerFactory.getLogger(UsuariosDePruebaSeed.class);

    private static final int INTENTOS = 60;
    private static final long ESPERA_MS = 15_000;

    private record UsuarioDePrueba(String email, String nombre, String apellido, String rol) { }

    private static final List<UsuarioDePrueba> USUARIOS = List.of(
        new UsuarioDePrueba(DatosEjemploSeed.EMAIL_DONANTE_PRUEBA, "Ana", "Pérez", "DONANTE"),
        new UsuarioDePrueba(DatosEjemploSeed.EMAIL_ENTIDAD_PRUEBA, "Comedor Los Amigos", null, "ENTIDAD_BENEFICIARIA")
    );

    private final PersonaRepository personas;
    private final GestorPersonas gestorPersonas;
    private final ClienteAutenticacion autenticacion;

    public UsuariosDePruebaSeed(PersonaRepository personas, GestorPersonas gestorPersonas,
            ClienteAutenticacion autenticacion) {
        this.personas = personas;
        this.gestorPersonas = gestorPersonas;
        this.autenticacion = autenticacion;
    }

    public void vincularEnSegundoPlano() {
        Thread hilo = new Thread(this::vincularConReintentos, "seed-usuarios-prueba");
        hilo.setDaemon(true);
        hilo.start();
    }

    private void vincularConReintentos() {
        for (int intento = 1; intento <= INTENTOS; intento++) {
            try {
                USUARIOS.forEach(this::vincular);
                return;
            } catch (RuntimeException e) {
                if (intento == 1 || intento % 10 == 0) {
                    log.info("Usuarios de prueba: autenticación todavía no responde ({}); se reintenta", e.getMessage());
                }
            }
            try {
                Thread.sleep(ESPERA_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        log.warn("No se pudieron vincular los usuarios de prueba: autenticación no respondió");
    }

    /** Lanza excepción solo si autenticación no responde (para reintentar). */
    private void vincular(UsuarioDePrueba usuario) {
        Optional<Persona> persona = personas.buscarPorEmail(usuario.email());
        if (persona.isEmpty()) {
            log.warn("Usuario de prueba {}: no hay persona con ese email (¿base vieja? ver README)", usuario.email());
            return;
        }
        if (persona.get().tieneUsuario()) {
            return;
        }
        ResultadoAltaLote resultado = autenticacion.darUsuarios(List.of(new AltaUsuarioLote(
            persona.get().getId(), usuario.email(), usuario.nombre(), usuario.apellido(), usuario.rol()))).get(0);
        if (resultado.idUsuario() == null) {
            log.warn("Usuario de prueba {}: {}", usuario.email(), resultado.error());
            return;
        }
        gestorPersonas.vincular(persona.get().getId(), resultado.idUsuario());
        log.info("Usuario de prueba {} vinculado", usuario.email());
    }
}
