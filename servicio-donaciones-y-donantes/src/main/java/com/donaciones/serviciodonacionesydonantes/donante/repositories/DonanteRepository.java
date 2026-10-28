package com.donaciones.serviciodonacionesydonantes.donante.repositories;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;

/**
 * Acceso a {@code donaciones.donante}. El id del donante es el id de su persona (PK compartida).
 * Las búsquedas por documento y email ignoran mayúsculas, igual que las de persona.
 */
public interface DonanteRepository {

    /**
     * Guarda la persona del donante (con su dirección y contactos) y luego el donante. Inserta si es nuevo
     * o actualiza si ya existe. Devuelve la instancia gestionada, que puede ser distinta de la recibida:
     * como {@code donaciones} aún no se persiste, la devuelta tiene esa lista vacía.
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

    /**
     * Donantes sin notificar cuya última interacción fue hace {@code dias} o más. No filtra por "tiene
     * donaciones" (todavía no se persisten): el caller debe seguir validando con
     * {@link Donante#debeNotificarInactividad(int)}.
     */
    List<Donante> buscarInactivosSinNotificar(int dias);

    /** Borra solo la fila de {@code donante}; la persona queda. Falla si el donante tiene donaciones (FK RESTRICT). */
    void eliminar(Donante donante);

    /** @return {@code false} si no existía un donante con ese id. */
    boolean eliminarPorId(UUID id);
}
