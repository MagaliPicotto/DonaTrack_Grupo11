package com.donatrack.incentivos.donaciones.client;

import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;
import com.donatrack.incentivos.donaciones.dominio.PersonaDonante;
import com.donatrack.incentivos.donaciones.client.dto.PersonaDeUsuarioResponse;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface ClienteServicioDonaciones {

    HistorialDonaciones obtenerDonacionesPersona(UUID idPersona, LocalDate desde, LocalDate hasta);

    /** Donaciones de todos los donantes registradas en el rango (para las estadísticas del sistema). */
    default HistorialDonaciones obtenerDonacionesSistema(LocalDate desde, LocalDate hasta) {
        throw new UnsupportedOperationException("Obtener donaciones del sistema no implementado.");
    }

    default PersonaDonante obtenerPersona(UUID idPersona) {
        throw new UnsupportedOperationException("Obtener persona no implementado.");
    }

    /** Persona vinculada a un usuario de Keycloak, o vacío si no tiene (admins, choferes). */
    default Optional<PersonaDeUsuarioResponse> obtenerPersonaDeUsuario(String idUsuario) {
        throw new UnsupportedOperationException("Obtener persona de usuario no implementado.");
    }
}
