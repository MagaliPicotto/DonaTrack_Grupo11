package com.donaciones.serviciodonacionesydonantes.donante.services;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import com.donaciones.serviciodonacionesydonantes.persona.models.Persona;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;
import com.donaciones.serviciodonacionesydonantes.persona.repositories.PersonaRepository;
import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.ClienteAutenticacion;
import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.dto.AltaUsuarioLote;
import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.dto.ResultadoAltaLote;
import com.donaciones.serviciodonacionesydonantes.usuario.service.GestorPersonasUsuario;

/**
 * Da usuario a los donantes importados por CSV/XLSX (R20) que todavía no tienen. Corre en segundo plano porque con
 * miles de filas tarda minutos (Keycloak crea cada usuario y hashea su contraseña): la importación responde apenas
 * se guardan las personas. Pide los usuarios en lotes; un lote que falla se registra y se sigue con el próximo.
 * Volver a importar el archivo completa a quienes hayan quedado sin usuario (autenticación es idempotente por email).
 */
@Component
public class AsignadorUsuariosImportados {

    private static final Logger log = LoggerFactory.getLogger(AsignadorUsuariosImportados.class);
    private static final String ROL_DONANTE = "DONANTE";

    private final PersonaRepository personaRepository;
    private final ClienteAutenticacion autenticacion;
    private final GestorPersonasUsuario gestorPersonasUsuario;
    private final int tamanioLote;

    public AsignadorUsuariosImportados(PersonaRepository personaRepository, ClienteAutenticacion autenticacion,
            GestorPersonasUsuario gestorPersonasUsuario,
            @Value("${app.importacion.tamanio-lote-usuarios:500}") int tamanioLote) {
        this.personaRepository = personaRepository;
        this.autenticacion = autenticacion;
        this.gestorPersonasUsuario = gestorPersonasUsuario;
        this.tamanioLote = tamanioLote;
    }

    @Async
    public void asignarEnSegundoPlano(List<UUID> idsPersona) {
        asignar(idsPersona);
    }

    /** Versión sincrónica (la usa el proceso en segundo plano y los tests). Devuelve cuántos usuarios se vincularon. */
    public int asignar(List<UUID> idsPersona) {
        int vinculados = 0;
        int errores = 0;
        for (int desde = 0; desde < idsPersona.size(); desde += tamanioLote) {
            List<AltaUsuarioLote> lote = idsPersona.subList(desde, Math.min(desde + tamanioLote, idsPersona.size()))
                .stream()
                .map(personaRepository::buscarPorId)
                .flatMap(Optional::stream)
                .filter(persona -> !persona.tieneUsuario() && persona.emailDeContacto() != null)
                .map(AsignadorUsuariosImportados::alta)
                .toList();
            if (lote.isEmpty()) {
                continue;
            }
            List<ResultadoAltaLote> resultados;
            try {
                resultados = autenticacion.darUsuarios(lote);
            } catch (RuntimeException e) {
                log.error("Falló un lote de {} usuarios de la importación: {}", lote.size(), e.getMessage());
                errores += lote.size();
                continue;
            }
            for (ResultadoAltaLote resultado : resultados) {
                if (resultado.idUsuario() == null) {
                    log.warn("La persona {} quedó sin usuario: {}", resultado.idPersona(), resultado.error());
                    errores++;
                    continue;
                }
                try {
                    gestorPersonasUsuario.vincular(resultado.idPersona(), resultado.idUsuario());
                    vinculados++;
                } catch (RuntimeException e) {
                    log.warn("No se pudo vincular la persona {} a su usuario: {}", resultado.idPersona(), e.getMessage());
                    errores++;
                }
            }
        }
        log.info("Usuarios de la importación: {} vinculados, {} con error", vinculados, errores);
        return vinculados;
    }

    private static AltaUsuarioLote alta(Persona persona) {
        String nombre = "";
        String apellido = "";
        if (persona instanceof PersonaHumana humana) {
            nombre = humana.getNombre();
            apellido = humana.getApellido();
        } else if (persona instanceof PersonaJuridica juridica) {
            nombre = juridica.getRazonSocial();
        }
        return new AltaUsuarioLote(persona.getId(), persona.emailDeContacto(), nombre, apellido, ROL_DONANTE);
    }
}
