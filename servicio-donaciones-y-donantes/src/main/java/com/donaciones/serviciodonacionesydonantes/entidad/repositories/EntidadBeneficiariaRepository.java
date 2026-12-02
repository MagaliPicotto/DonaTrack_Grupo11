package com.donaciones.serviciodonacionesydonantes.entidad.repositories;

import java.util.List;

import com.donaciones.serviciodonacionesydonantes.donaciones.dto.OrdenListado;
import java.util.Optional;
import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;

/**
 * Acceso a {@code donaciones.entidad_beneficiaria}. El CUIT es el número de documento de la persona jurídica
 * de la entidad; se compara ignorando mayúsculas y sin mirar el tipo de documento (igual que
 * {@code GestorEntidadesBeneficiarias}).
 */
public interface EntidadBeneficiariaRepository {

    /**
     * Guarda la persona jurídica de la entidad (con su dirección) y luego la entidad. Inserta si es nueva o
     * actualiza si ya existe. Devuelve la instancia gestionada, que puede ser distinta de la recibida: como las
     * necesidades todavía no se persisten, la devuelta tiene esa lista vacía.
     */
    EntidadBeneficiaria guardar(EntidadBeneficiaria entidad);

    Optional<EntidadBeneficiaria> buscarPorId(UUID id);

    List<EntidadBeneficiaria> buscarTodas();

    /**
     * Página de entidades ordenadas por razón social (pagina empieza en 0). texto: coincidencia parcial, sin
     * distinguir mayúsculas, en razón social, rubro o ciudad; null no filtra.
     */
    /** bajas: null solo las activas, true solo las dadas de baja, false todas. orden: nombre, tipo o ciudad. */
    List<EntidadBeneficiaria> buscarPagina(String texto, Boolean bajas, OrdenListado orden, int pagina, int tamanio);

    long contar(String texto, Boolean bajas);

    Optional<EntidadBeneficiaria> buscarPorCuit(String cuit);

    /** Entidad cuya persona jurídica es esa persona. */
    Optional<EntidadBeneficiaria> buscarPorIdPersona(UUID idPersona);

    /** {@code true} si hay una entidad con ese CUIT distinta de {@code idExcluido} (si se informa). */
    boolean existePorCuit(String cuit, UUID idExcluido);

    /** Borra la entidad; su persona jurídica se conserva. */
    void eliminar(EntidadBeneficiaria entidad);

    /** @return {@code false} si no existía una entidad con ese id. */
    boolean eliminarPorId(UUID id);
}
