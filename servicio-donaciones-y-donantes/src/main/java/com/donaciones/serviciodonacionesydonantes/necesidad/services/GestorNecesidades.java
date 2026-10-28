package com.donaciones.serviciodonacionesydonantes.necesidad.services;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.categoria.services.GestorCategoria;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.entidad.service.GestorEntidadesBeneficiarias;
import com.donaciones.serviciodonacionesydonantes.excepciones.NoEncontradoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.ModificarNecesidadExtraordinariaDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.ModificarNecesidadRecurrenteDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.NecesidadDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.NecesidadExtraordinariaDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.NecesidadRecurrenteDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadExtraordinaria;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadRecurrente;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.PeriodoNecesidad;

@Service
public class GestorNecesidades {
    // Lista concurrente: la leen el job de períodos y los requests a la vez.
    private final List<Necesidad> necesidades = new CopyOnWriteArrayList<>();
    private int ultimoId = 0;
    private final GestorEntidadesBeneficiarias gestorEntidades;
    private final GestorCategoria gestorCategoria;
    private final GestorAsignacion gestorAsignacion;

    public GestorNecesidades(
        GestorEntidadesBeneficiarias gestorEntidades,
        GestorCategoria gestorCategoria,
        GestorAsignacion gestorAsignacion
    ) {
        this.gestorEntidades = gestorEntidades;
        this.gestorCategoria = gestorCategoria;
        this.gestorAsignacion = gestorAsignacion;
    }

    /** Crea la necesidad (recurrente o extraordinaria según el DTO) para la entidad y le asigna un id. */
    public synchronized Necesidad crearNecesidad(NecesidadDto dto, int idEntidad) {
        EntidadBeneficiaria entidad = obtenerEntidad(idEntidad);
        Subcategoria subcategoria = buscarSubcategoria(dto.subcategoria());
        int id = this.ultimoId + 1;

        Necesidad necesidad;
        if (dto instanceof NecesidadRecurrenteDto recurrente) {
            necesidad = new NecesidadRecurrente(
                id,
                subcategoria,
                recurrente.descripcion(),
                recurrente.tipoPeriodo(),
                inicioPrimerPeriodo(recurrente.inicioPeriodo()),
                recurrente.cantidadSolicitada(),
                this.gestorAsignacion
            );
        } else if (dto instanceof NecesidadExtraordinariaDto extraordinaria) {
            necesidad = new NecesidadExtraordinaria(
                id,
                subcategoria,
                extraordinaria.descripcion(),
                extraordinaria.cantidadSolicitada(),
                extraordinaria.situacion(),
                this.gestorAsignacion
            );
        } else {
            throw new SolicitudInvalidaException("Tipo de necesidad no soportado");
        }

        this.ultimoId = id;
        entidad.agregarNecesidad(necesidad);
        this.necesidades.add(necesidad);
        return necesidad;
    }

    /** Modifica descripción, cantidad y (opcionalmente) tipo de período de una recurrente. */
    public Necesidad modificarNecesidad(ModificarNecesidadRecurrenteDto dto) {
        NecesidadRecurrente recurrente = obtenerRecurrente(dto.id());

        // La cantidad se valida primero: si falla, no queda nada a medio modificar.
        recurrente.setCantidadSolicitada(dto.cantidadSolicitada());
        recurrente.setDescripcion(dto.descripcion());
        if (dto.tipoPeriodo() != null && dto.tipoPeriodo() != recurrente.getTipoPeriodo()) {
            recurrente.cambiarTipoPeriodo(dto.tipoPeriodo());
        }
        return recurrente;
    }

    /** Modifica descripción y cantidad de una extraordinaria. */
    public Necesidad modificarNecesidad(ModificarNecesidadExtraordinariaDto dto) {
        Necesidad necesidad = obtenerNecesidad(dto.id());
        if (!(necesidad instanceof NecesidadExtraordinaria extraordinaria)) {
            throw new SolicitudInvalidaException("La necesidad con id " + dto.id() + " no es extraordinaria");
        }

        extraordinaria.setCantidadSolicitada(dto.cantidadSolicitada());
        extraordinaria.setDescripcion(dto.descripcion());
        return extraordinaria;
    }

    /** Borrado lógico: la necesidad queda inactiva y conserva su historial. Se puede reactivar. */
    public void eliminarNecesidad(int id) {
        obtenerNecesidad(id).desactivar();
    }

    public void reactivarNecesidad(int id) {
        obtenerNecesidad(id).reactivar();
    }

    public Necesidad obtenerNecesidad(int id) {
        Necesidad necesidad = this.necesidades.stream()
            .filter(n -> n.getId() == id)
            .findFirst()
            .orElseThrow(() -> new NoEncontradoException("No existe la necesidad con id " + id));
        verificarPeriodo(necesidad);
        return necesidad;
    }

    public List<Necesidad> listarNecesidades(Boolean activa, Boolean satisfecha) {
        return filtrar(this.necesidades, activa, satisfecha);
    }

    public List<Necesidad> listarNecesidadesDeEntidad(int idEntidad, Boolean activa, Boolean satisfecha) {
        return filtrar(obtenerEntidad(idEntidad).getNecesidades(), activa, satisfecha);
    }

    /** Períodos ya cerrados de una recurrente (el actual no está incluido). */
    public List<PeriodoNecesidad> obtenerHistorialPeriodos(int id) {
        return List.copyOf(obtenerRecurrente(id).getHistorialPeriodos());
    }

    public List<Necesidad> getNecesidades() {
        return List.copyOf(this.necesidades);
    }

    // Helpers

    private NecesidadRecurrente obtenerRecurrente(int id) {
        Necesidad necesidad = obtenerNecesidad(id);
        if (!(necesidad instanceof NecesidadRecurrente recurrente)) {
            throw new SolicitudInvalidaException("La necesidad con id " + id + " no es recurrente");
        }
        return recurrente;
    }

    private EntidadBeneficiaria obtenerEntidad(int idEntidad) {
        EntidadBeneficiaria entidad = this.gestorEntidades.obtenerPorId(idEntidad);
        if (entidad == null) {
            throw new NoEncontradoException("No existe la entidad beneficiaria con id " + idEntidad);
        }
        return entidad;
    }

    private Subcategoria buscarSubcategoria(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new SolicitudInvalidaException("No existe la subcategoría: " + nombre);
        }
        try {
            return this.gestorCategoria.buscarSubcategoriaPorNombre(nombre);
        } catch (IllegalArgumentException e) {
            throw new SolicitudInvalidaException("No existe la subcategoría: " + nombre);
        }
    }

    // Si no se manda inicio, el primer período arranca hoy; no se aceptan fechas pasadas.
    private LocalDate inicioPrimerPeriodo(LocalDate inicio) {
        LocalDate hoy = LocalDate.now();
        if (inicio == null) {
            return hoy;
        }
        if (inicio.isBefore(hoy)) {
            throw new SolicitudInvalidaException("El inicio del período (" + inicio + ") no puede ser anterior a hoy");
        }
        return inicio;
    }

    // Verificación "al usar la necesidad": evita mostrar un período vencido entre corridas del job.
    private void verificarPeriodo(Necesidad necesidad) {
        if (necesidad instanceof NecesidadRecurrente recurrente) {
            recurrente.verificarFinPeriodo();
        }
    }

    private List<Necesidad> filtrar(Collection<Necesidad> origen, Boolean activa, Boolean satisfecha) {
        origen.forEach(this::verificarPeriodo);
        return origen.stream()
            .filter(n -> activa == null || n.isActiva() == activa)
            .filter(n -> satisfecha == null || n.estaSatisfecha() == satisfecha)
            .toList();
    }
}
