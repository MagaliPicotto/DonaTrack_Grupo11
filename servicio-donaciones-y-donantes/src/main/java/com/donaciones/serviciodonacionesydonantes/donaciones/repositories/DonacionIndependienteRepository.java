package com.donaciones.serviciodonacionesydonantes.donaciones.repositories;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EstadoDonacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.TipoEstadoDonacion;

/** Acceso a {@code donaciones.donacion_independiente}. */
public interface DonacionIndependienteRepository {

    /** Inserta o actualiza el segmento y, si todavía no tiene id, la fila del estado actual. */
    DonacionIndependiente guardar(DonacionIndependiente segmento);

    Optional<DonacionIndependiente> buscarPorId(UUID id);

    List<DonacionIndependiente> buscarTodas();

    /** Donaciones del donante. Los filtros en null no acotan; categoria y subcategoria van por nombre. */
    List<DonacionIndependiente> listarPorDonante(
        UUID idDonante,
        LocalDate fechaDesde,
        LocalDate fechaHasta,
        TipoEstadoDonacion estado,
        String categoria,
        String subcategoria
    );

    /** Todas las donaciones que cumplen el filtro, de la más vieja a la más nueva. */
    List<DonacionIndependiente> listar(FiltroDonaciones filtro);

    /** Página de donaciones que cumplen el filtro, de la más nueva a la más vieja. pagina empieza en 0. */
    List<DonacionIndependiente> buscar(FiltroDonaciones filtro, int pagina, int tamanio);

    long contar(FiltroDonaciones filtro);

    /**
     * Para cada entidad: cuántas donaciones recibió (asignadas a ella y en ENTREGADO) y cuándo fue la última entrega,
     * en una sola consulta agrupada. Las entidades sin entregas no vienen.
     */
    default java.util.Map<UUID, EntregasDeEntidad> entregasPorEntidad(java.util.Collection<UUID> idsEntidades) {
        throw new UnsupportedOperationException("entregasPorEntidad");
    }

    /**
     * Donaciones que pasaron a ENTREGADO en cada mes de [desde, hasta], en una sola consulta agrupada. Solo vienen los
     * meses con entregas (los demás valen 0).
     */
    default java.util.Map<java.time.YearMonth, Long> contarEntregadasPorMes(java.time.YearMonth desde, java.time.YearMonth hasta) {
        throw new UnsupportedOperationException("contarEntregadasPorMes");
    }

    /** Actualiza un estado ya guardado (por ejemplo, la foto de recepción de ENTREGADO). */
    void actualizarEstado(EstadoDonacion estado);

    /** Todos los cambios de estado de la donación, del más viejo al más nuevo. */
    List<EstadoDonacion> historial(UUID idDonacion);

    /** Historial de varias donaciones en una sola consulta, de la más vieja a la más nueva. Sin estados: no aparece. */
    java.util.Map<UUID, List<EstadoDonacion>> historiales(java.util.Collection<UUID> idsDonaciones);
}
