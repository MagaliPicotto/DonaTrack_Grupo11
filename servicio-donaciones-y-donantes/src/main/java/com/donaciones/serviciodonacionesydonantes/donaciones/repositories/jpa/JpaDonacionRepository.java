package com.donaciones.serviciodonacionesydonantes.donaciones.repositories.jpa;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.donaciones.serviciodonacionesydonantes.donaciones.models.Donacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.repositories.DonacionIndependienteRepository;
import com.donaciones.serviciodonacionesydonantes.donaciones.repositories.DonacionRepository;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Repository
@Transactional(readOnly = true)
public class JpaDonacionRepository implements DonacionRepository {

    @PersistenceContext
    private EntityManager em;

    private final DonacionIndependienteRepository segmentos;

    public JpaDonacionRepository(DonacionIndependienteRepository segmentos) {
        this.segmentos = segmentos;
    }

    @Override
    @Transactional
    public Donacion guardar(Donacion donacion) {
        reenganchar(donacion);
        if (donacion.getId() == null) {
            em.persist(donacion);
        } else {
            donacion = em.merge(donacion);
        }
        for (DonacionIndependiente segmento : donacion.getSegmentaciones()) {
            segmentos.guardar(segmento);
        }
        return donacion;
    }

    private void reenganchar(Donacion donacion) {
        Donante donante = donacion.getDonante();
        if (donante != null && donante.getId() != null && !em.contains(donante)) {
            // find y no getReference: la respuesta del alta lee el nombre del donante después de cerrar la sesión, y
            // un proxy sin inicializar tira LazyInitializationException (500 aunque la donación quedó guardada).
            donacion.setDonante(em.find(Donante.class, donante.getId()));
        }
        PersonaHumana representante = donacion.getRepresentante();
        if (representante != null && representante.getId() != null && !em.contains(representante)) {
            donacion.setRepresentante(em.getReference(PersonaHumana.class, representante.getId()));
        }
    }

    @Override
    public Optional<Donacion> buscarPorId(UUID id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(em.find(Donacion.class, id));
    }

    @Override
    public boolean existePorDonante(UUID idDonante) {
        if (idDonante == null) {
            return false;
        }
        Long cantidad = em.createQuery(
                        "select count(d) from Donacion d where d.donante.id = :id", Long.class)
                .setParameter("id", idDonante)
                .getSingleResult();
        return cantidad > 0;
    }

    @Override
    @Transactional
    public void darDeBaja(UUID idDonacion, LocalDate fecha) {
        em.createQuery("update Donacion d set d.fechaBaja = :fecha where d.id = :id")
                .setParameter("fecha", fecha)
                .setParameter("id", idDonacion)
                .executeUpdate();
    }

    @Override
    @Transactional
    public void actualizarDescripcion(UUID idDonacion, String descripcion) {
        em.createQuery("update Donacion d set d.descripcion = :descripcion where d.id = :id")
                .setParameter("descripcion", descripcion)
                .setParameter("id", idDonacion)
                .executeUpdate();
    }
}
