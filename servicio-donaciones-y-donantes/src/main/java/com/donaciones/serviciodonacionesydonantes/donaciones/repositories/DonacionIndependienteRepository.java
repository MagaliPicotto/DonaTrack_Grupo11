package com.donaciones.serviciodonacionesydonantes.donaciones.repositories;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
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
}
