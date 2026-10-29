package com.donaciones.serviciodonacionesydonantes.entidad.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.NoEncontradoException;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;

@Service
public class GestorEntidadesBeneficiarias {
    // Lista concurrente: la leen los jobs de asignación y los requests a la vez.
    private final List<EntidadBeneficiaria> entidadesBeneficiarias = new CopyOnWriteArrayList<>();

    public List<EntidadBeneficiaria> getEntidadesBeneficiarias() {
        return Collections.unmodifiableList(entidadesBeneficiarias);
    }

    /** Da de alta la entidad y le asigna su id. El CUIT no puede repetirse. */
    public synchronized EntidadBeneficiaria crear(EntidadBeneficiaria entidad) {
        validarDocumentoDisponible(cuitDe(entidad), null);

        entidad.setId(UUID.randomUUID());
        entidadesBeneficiarias.add(entidad);
        return entidad;
    }

    public EntidadBeneficiaria obtenerPorId(UUID id) {
        return entidadesBeneficiarias.stream()
            .filter(e -> Objects.equals(e.getId(), id))
            .findFirst()
            .orElseThrow(() -> new NoEncontradoException("No existe la entidad beneficiaria con id " + id));
    }

    /** Falla con 409 si otra entidad (distinta de {@code idExcluido}, si se informa) ya usa ese CUIT. */
    public void validarDocumentoDisponible(String documento, UUID idExcluido) {
        boolean repetido = entidadesBeneficiarias.stream()
            .anyMatch(e -> cuitDe(e).equals(documento) && (idExcluido == null || !e.getId().equals(idExcluido)));
        if (repetido) {
            throw new ConflictoException("Ya existe una entidad beneficiaria con el documento " + documento);
        }
    }

    /** Elimina la entidad; sus necesidades quedan desactivadas (conservan su historial). */
    public void eliminar(UUID id) {
        EntidadBeneficiaria entidad = obtenerPorId(id);
        entidad.getNecesidades().forEach(Necesidad::desactivar);
        entidadesBeneficiarias.remove(entidad);
    }

    public List<EntidadBeneficiaria> obtenerConNecesidadesInsatisfechas() {
        List<EntidadBeneficiaria> entidadesConNecesidadesInsatisfechas = new ArrayList<>();

        for (EntidadBeneficiaria entidad : entidadesBeneficiarias) {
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

    private String cuitDe(EntidadBeneficiaria entidad) {
        return entidad.getPersonaJuridica().getDocumento().getDetalle();
    }
}
