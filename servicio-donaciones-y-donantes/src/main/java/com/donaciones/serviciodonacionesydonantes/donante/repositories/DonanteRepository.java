package com.donaciones.serviciodonacionesydonantes.donante.repositories;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;

/**
 * Acceso a {@code donaciones.donante}. El id del donante es el id de su persona (PK compartida).
 * Las búsquedas por documento y email ignoran mayúsculas, igual que las de persona.
 */
public interface DonanteRepository {

    /**
     * Guarda la persona del donante (con su dirección y contactos) y luego el donante. Inserta si es nuevo
     * (queda con el id de su persona) o actualiza si ya existe. Devuelve la instancia gestionada, que puede ser distinta de la recibida.
     */
    Donante guardar(Donante donante);

    Optional<Donante> buscarPorId(UUID id);

    List<Donante> buscarTodos();

    /**
     * Donante cuya persona tiene ese documento <b>o</b>, si es jurídica, alguno de sus representantes
     * lo tiene (misma regla que usa hoy {@code DonanteService} para detectar documentos repetidos).
     */
    Optional<Donante> buscarPorDocumento(TipoDocumento tipo, String detalle);

    /** Misma regla que {@link #buscarPorDocumento}. */
    boolean existePorDocumento(TipoDocumento tipo, String detalle);

    /** Donante con un contacto de tipo MAIL con ese detalle. */
    Optional<Donante> buscarPorEmail(String email);

    /** Donante cuya persona está vinculada a ese usuario de Keycloak (claim {@code sub} del token). */
    Optional<Donante> buscarPorUsuario(String idUsuario);

    /**
     * Donantes sin notificar cuya última interacción fue hace {@code dias} o más. No filtra por "tiene
     * donaciones": eso se consulta en el repositorio de donaciones.
     */
    List<Donante> buscarInactivosSinNotificar(int dias);

    /**
     * Persona humana de un donante o representante de un donante jurídico, por tipo y número de documento.
     * (Los representantes son personas humanas que no tienen fila en {@code donante}.)
     */
    Optional<PersonaHumana> buscarPersonaHumana(TipoDocumento tipo, String detalle);

    /** Igual que {@link #buscarPersonaHumana} pero buscando solo por número de documento. */
    Optional<PersonaHumana> buscarPersonaHumanaPorNumeroDocumento(String detalle);

    // No hay eliminar: los donantes no se borran (a futuro se desactivará su usuario, el donante sigue existiendo).
}
