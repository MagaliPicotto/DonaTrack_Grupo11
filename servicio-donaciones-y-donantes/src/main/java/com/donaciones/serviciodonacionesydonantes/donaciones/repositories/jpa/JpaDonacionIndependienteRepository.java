package com.donaciones.serviciodonacionesydonantes.donaciones.repositories.jpa;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.donaciones.serviciodonacionesydonantes.bien.models.Bien;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.Donacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EstadoDonacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EstadoDonacionTipo;
import com.donaciones.serviciodonacionesydonantes.donaciones.repositories.DonacionIndependienteRepository;
import com.donaciones.serviciodonacionesydonantes.persona.models.Documento;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Repository
@Transactional(readOnly = true)
public class JpaDonacionIndependienteRepository implements DonacionIndependienteRepository {

    @PersistenceContext
    private EntityManager em;

    @Override
    @Transactional
    public DonacionIndependiente guardar(DonacionIndependiente segmento) {
        reenganchar(segmento);
        DonacionIndependiente gestionado = segmento.getId() == null ? persistir(segmento) : em.merge(segmento);
        persistirEstados(gestionado, segmento);
        adoptarEstado(gestionado);
        return gestionado;
    }

    private DonacionIndependiente persistir(DonacionIndependiente segmento) {
        em.persist(segmento);
        return segmento;
    }

    /**
     * Los estados nuevos están en el objeto que armó el gestor. Si {@code merge} devolvió otra instancia,
     * se insertan igual, apuntando al segmento ya gestionado.
     */
    private void persistirEstados(DonacionIndependiente gestionado, DonacionIndependiente origen) {
        for (EstadoDonacion estado : origen.estadosPorPersistir()) {
            if (estado.getId() == null) {
                estado.asignarDonacion(gestionado);
                em.persist(estado);
            }
        }
        origen.estadosPersistidos();
        if (gestionado != origen) {
            gestionado.adoptarEstadoPersistido(origen.estadoActual());
            gestionado.estadosPersistidos();
        }
    }

    private void reenganchar(DonacionIndependiente segmento) {
        Donacion donacion = segmento.getDonacion();
        if (donacion != null && donacion.getId() != null && !em.contains(donacion)) {
            segmento.setDonacion(em.getReference(Donacion.class, donacion.getId()));
        }
        for (Bien bien : segmento.getBienes()) {
            Subcategoria subcategoriaBien = bien.getSubCategoria();
            if (subcategoriaBien != null && subcategoriaBien.getId() != null && !em.contains(subcategoriaBien)) {
                bien.setSubCategoria(em.getReference(Subcategoria.class, subcategoriaBien.getId()));
            }
        }
        if (!segmento.getBienes().isEmpty()) {
            segmento.copiarDatosDelBien(segmento.getBienes().get(0));
        }
    }

    private void adoptarEstado(DonacionIndependiente segmento) {
        if (segmento.getId() == null || segmento.estadoActual() != null) {
            return;
        }
        EstadoDonacionTipo tipo = segmento.tipoEstadoActual();
        if (tipo == null) {
            return;
        }
        List<EstadoDonacion> filas = em.createQuery(
                        "select e from EstadoDonacion e where e.donacion.id = :id and type(e) = :tipo"
                                + " order by e.fechaCambio desc",
                        EstadoDonacion.class)
                .setParameter("id", segmento.getId())
                .setParameter("tipo", tipo.clase())
                .setMaxResults(1)
                .getResultList();
        filas.stream().findFirst().ifPresent(segmento::adoptarEstadoPersistido);
    }

    @Override
    public Optional<DonacionIndependiente> buscarPorId(UUID id) {
        if (id == null) {
            return Optional.empty();
        }
        DonacionIndependiente segmento = em.find(DonacionIndependiente.class, id);
        if (segmento != null) {
            adoptarEstado(segmento);
        }
        return Optional.ofNullable(segmento);
    }

    @Override
    public List<DonacionIndependiente> buscarTodas() {
        List<DonacionIndependiente> segmentos = em.createQuery(
                        "select s from DonacionIndependiente s order by s.id", DonacionIndependiente.class)
                .getResultList();
        segmentos.forEach(this::adoptarEstado);
        return segmentos;
    }

    @Override
    public List<DonacionIndependiente> listarPorDonante(UUID idDonante, LocalDate fechaDesde, LocalDate fechaHasta) {
        if (idDonante == null) {
            return List.of();
        }
        List<DonacionIndependiente> segmentos = em.createQuery(
                        "select s from DonacionIndependiente s"
                                + " where s.donacion.donante.id = :id"
                                + " and (:desde is null or s.donacion.fecha >= :desde)"
                                + " and (:hasta is null or s.donacion.fecha <= :hasta)"
                                + " order by s.donacion.fecha",
                        DonacionIndependiente.class)
                .setParameter("id", idDonante)
                .setParameter("desde", fechaDesde)
                .setParameter("hasta", fechaHasta)
                .getResultList();
        segmentos.forEach(this::adoptarEstado);
        return segmentos;
    }

    @Override
    public List<DonacionIndependiente> listarPorDocumento(Documento documento, LocalDate fechaDesde, LocalDate fechaHasta) {
        if (documento == null || documento.getTipo() == null || documento.getDetalle() == null) {
            return List.of();
        }
        List<DonacionIndependiente> segmentos = em.createQuery(
                        "select s from DonacionIndependiente s"
                                + " join s.donacion d"
                                + " join d.donante donante"
                                + " join donante.persona persona"
                                + " where ("
                                + "   (type(persona) = PersonaHumana"
                                + "     and persona.documento.tipo = :tipo"
                                + "     and lower(persona.documento.detalle) = lower(:detalle))"
                                + "   or (type(persona) = PersonaJuridica"
                                + "     and d.representante.documento.tipo = :tipo"
                                + "     and lower(d.representante.documento.detalle) = lower(:detalle))"
                                + " )"
                                + " and (:desde is null or d.fecha >= :desde)"
                                + " and (:hasta is null or d.fecha <= :hasta)"
                                + " order by d.fecha",
                        DonacionIndependiente.class)
                .setParameter("tipo", documento.getTipo())
                .setParameter("detalle", documento.getDetalle())
                .setParameter("desde", fechaDesde)
                .setParameter("hasta", fechaHasta)
                .getResultList();
        segmentos.forEach(this::adoptarEstado);
        return segmentos;
    }
}
