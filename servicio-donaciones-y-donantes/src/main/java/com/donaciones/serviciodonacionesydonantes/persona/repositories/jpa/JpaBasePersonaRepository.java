package com.donaciones.serviciodonacionesydonantes.persona.repositories.jpa;

import java.util.UUID;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import com.donaciones.serviciodonacionesydonantes.persona.models.Persona;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;
import com.donaciones.serviciodonacionesydonantes.persona.repositories.BasePersonaRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * Implementación común sobre {@link EntityManager}. Las consultas se arman sobre la entidad
 * {@code T}, por lo que las de {@code Persona} son polimórficas y las de las subclases solo
 * devuelven filas de su tipo.
 */
@Transactional(readOnly = true)
abstract class JpaBasePersonaRepository<T extends Persona> implements BasePersonaRepository<T> {

    @PersistenceContext
    protected EntityManager em;

    @Autowired
    private UbicacionResolver ubicacionResolver;

    private final Class<T> tipo;

    protected JpaBasePersonaRepository(Class<T> tipo) {
        this.tipo = tipo;
    }

    protected String entidad() {
        return tipo.getSimpleName();
    }

    @Override
    @Transactional
    public T guardar(T persona) {
        resolverUbicaciones(persona);
        if (persona.getId() == null) {
            em.persist(persona);
            return persona;
        }
        return em.merge(persona);
    }

    /** Resuelve la dirección de la persona y la de sus representantes (que se guardan en cascada). */
    private void resolverUbicaciones(Persona persona) {
        ubicacionResolver.resolver(persona.getDireccion());
        if (persona instanceof PersonaJuridica juridica) {
            juridica.getRepresentantes().forEach(r -> ubicacionResolver.resolver(r.getDireccion()));
        }
    }

    @Override
    public Optional<T> buscarPorId(UUID id) {
        if (id == null) {
            return Optional.empty();
        }
        return em.createQuery("select p from " + entidad() + " p where p.id = :id", tipo)
                .setParameter("id", id)
                .getResultList().stream().findFirst();
    }

    @Override
    public List<T> buscarTodas() {
        return em.createQuery("select p from " + entidad() + " p order by p.id", tipo).getResultList();
    }

    @Override
    public Optional<T> buscarPorDocumento(TipoDocumento tipoDocumento, String detalle) {
        if (tipoDocumento == null || detalle == null) {
            return Optional.empty();
        }
        return em.createQuery("select p from " + entidad() + " p"
                        + " where p.documento.tipo = :tipo and lower(p.documento.detalle) = lower(:detalle)", tipo)
                .setParameter("tipo", tipoDocumento)
                .setParameter("detalle", detalle)
                .getResultList().stream().findFirst();
    }

    @Override
    public Optional<T> buscarPorNumeroDocumento(String detalle) {
        if (detalle == null) {
            return Optional.empty();
        }
        return em.createQuery("select p from " + entidad() + " p"
                        + " where lower(p.documento.detalle) = lower(:detalle)", tipo)
                .setParameter("detalle", detalle)
                .getResultList().stream().findFirst();
    }

    @Override
    public boolean existePorDocumento(TipoDocumento tipoDocumento, String detalle) {
        if (tipoDocumento == null || detalle == null) {
            return false;
        }
        Long cantidad = em.createQuery("select count(p) from " + entidad() + " p"
                        + " where p.documento.tipo = :tipo and lower(p.documento.detalle) = lower(:detalle)", Long.class)
                .setParameter("tipo", tipoDocumento)
                .setParameter("detalle", detalle)
                .getSingleResult();
        return cantidad > 0;
    }

    @Override
    @Transactional
    public void eliminar(T persona) {
        em.remove(em.contains(persona) ? persona : em.merge(persona));
    }

    @Override
    @Transactional
    public boolean eliminarPorId(UUID id) {
        Optional<T> persona = buscarPorId(id);
        persona.ifPresent(em::remove);
        return persona.isPresent();
    }
}
