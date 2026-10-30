package com.donaciones.serviciodonacionesydonantes.entidad.service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.entidad.repositories.EntidadBeneficiariaRepository;
import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.NoEncontradoException;
import com.donaciones.serviciodonacionesydonantes.necesidad.repositories.NecesidadRepository;

@Service
public class GestorEntidadesBeneficiarias {
    private final EntidadBeneficiariaRepository entidadRepository;
    // Las necesidades no son una columna de la entidad: viven en su tabla y se cargan en cada lectura.
    private final NecesidadRepository necesidadRepository;

    public GestorEntidadesBeneficiarias(
        EntidadBeneficiariaRepository entidadRepository,
        NecesidadRepository necesidadRepository
    ) {
        this.entidadRepository = entidadRepository;
        this.necesidadRepository = necesidadRepository;
    }

    public List<EntidadBeneficiaria> getEntidadesBeneficiarias() {
        return entidadRepository.buscarTodas().stream().map(this::conNecesidades).toList();
    }

    /** Da de alta la entidad y le asigna su id. El CUIT no puede repetirse. */
    public synchronized EntidadBeneficiaria crear(EntidadBeneficiaria entidad) {
        validarDocumentoDisponible(cuitDe(entidad), null);

        entidad.setId(UUID.randomUUID());
        return conNecesidades(entidadRepository.guardar(entidad));
    }

    /** Persiste los cambios de una entidad ya existente (por ejemplo, tras modificar su persona jurídica). */
    public EntidadBeneficiaria guardar(EntidadBeneficiaria entidad) {
        return conNecesidades(entidadRepository.guardar(entidad));
    }

    public EntidadBeneficiaria obtenerPorId(UUID id) {
        return entidadRepository.buscarPorId(id)
            .map(this::conNecesidades)
            .orElseThrow(() -> new NoEncontradoException("No existe la entidad beneficiaria con id " + id));
    }

    /** Falla con 409 si otra entidad (distinta de {@code idExcluido}, si se informa) ya usa ese CUIT. */
    public void validarDocumentoDisponible(String documento, UUID idExcluido) {
        if (entidadRepository.existePorCuit(documento, idExcluido)) {
            throw new ConflictoException("Ya existe una entidad beneficiaria con el documento " + documento);
        }
    }

    /**
     * Elimina la entidad. Si ya tiene necesidades (activas o no) da 409: la fila no se puede borrar sin perder
     * su historial, porque las necesidades la referencian.
     */
    public void eliminar(UUID id) {
        EntidadBeneficiaria entidad = obtenerPorId(id);
        if (!entidad.getNecesidades().isEmpty()) {
            throw new ConflictoException(
                "No se puede eliminar la entidad beneficiaria con id " + id + ": tiene necesidades registradas");
        }
        entidadRepository.eliminar(entidad);
    }

    public List<EntidadBeneficiaria> obtenerConNecesidadesInsatisfechas() {
        List<EntidadBeneficiaria> entidadesConNecesidadesInsatisfechas = new ArrayList<>();

        for (EntidadBeneficiaria entidad : getEntidadesBeneficiarias()) {
            if (!entidad.obtenerNecesidadesInsatisfechas().isEmpty()) {
                entidadesConNecesidadesInsatisfechas.add(entidad);
            }
        }

        return entidadesConNecesidadesInsatisfechas;
    }

    public List<DonacionIndependiente> obtenerDonacionesAsignadas(UUID id, List<Asignacion> asignaciones) {
        EntidadBeneficiaria entidad = obtenerPorId(id);

        return asignaciones.stream()
            .filter(asignacion -> asignacion.getEntidad().equals(entidad))
            .map(Asignacion::getDonacion)
            .toList();
    }

    private EntidadBeneficiaria conNecesidades(EntidadBeneficiaria entidad) {
        // Lista propia y modificable: entidad.agregarNecesidad(...) la sigue usando.
        entidad.setNecesidades(new ArrayList<>(necesidadRepository.buscarPorEntidad(entidad.getId())));
        return entidad;
    }

    private String cuitDe(EntidadBeneficiaria entidad) {
        return entidad.getPersonaJuridica().getDocumento().getDetalle();
    }
}
