package com.donaciones.serviciodonacionesydonantes.donante.repositories.jpa;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.donante.repositories.DonanteRepository;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoContacto;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;
import com.donaciones.serviciodonacionesydonantes.persona.repositories.PersonaRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Repository
@Transactional(readOnly = true)
public class JpaDonanteRepository implements DonanteRepository {

    // Documento propio o de un representante (si la persona es jurídica).
    private static final String COINCIDE_DOCUMENTO =
            "(d.persona.documento.tipo = :tipo and lower(d.persona.documento.detalle) = lower(:detalle)"
            + " or exists (select 1 from PersonaJuridica pj join pj.representantes r"
            + "            where pj.id = d.id and r.documento.tipo = :tipo"
            + "            and lower(r.documento.detalle) = lower(:detalle)))";

    // Persona humana que es donante, o representante de una persona jurídica que es donante.
    private static final String ES_DONANTE_O_REPRESENTANTE =
            "(exists (select 1 from Donante dp where dp.id = p.id)"
            + " or exists (select 1 from PersonaJuridica pj join pj.representantes r where r.id = p.id"
            + "            and exists (select 1 from Donante dj where dj.id = pj.id)))";

    @PersistenceContext
    private EntityManager em;

    private final PersonaRepository personaRepository;

    public JpaDonanteRepository(PersonaRepository personaRepository) {
        this.personaRepository = personaRepository;
    }

    @Override
    @Transactional
    public Donante guardar(Donante donante) {
        // La persona va primero: resuelve la dirección contra el catálogo y le asigna el id que el donante comparte.
        personaRepository.guardar(donante.getPersona());
        // Donante nuevo: persist (con @MapsId toma el id de la persona). merge con id null falla en Hibernate.
        if (donante.getId() == null || em.find(Donante.class, donante.getId()) == null) {
            em.persist(donante);
            return donante;
        }
        return em.merge(donante);
    }

    @Override
    public Optional<Donante> buscarPorId(UUID id) {
        if (id == null) return Optional.empty();
        
        return Optional.ofNullable(em.find(Donante.class, id));
    }

    @Override
    public List<Donante> buscarTodos() {
        return em.createQuery("select d from Donante d order by d.id", Donante.class).getResultList();
    }

    @Override
    public Optional<Donante> buscarPorDocumento(TipoDocumento tipo, String detalle) {
        if (tipo == null || detalle == null) {
            return Optional.empty();
        }
        return em.createQuery("select d from Donante d where " + COINCIDE_DOCUMENTO + " order by d.id", Donante.class)
                .setParameter("tipo", tipo)
                .setParameter("detalle", detalle)
                .setMaxResults(1)
                .getResultList().stream().findFirst();
    }

    @Override
    public boolean existePorDocumento(TipoDocumento tipo, String detalle) {
        if (tipo == null || detalle == null) {
            return false;
        }
        Long cantidad = em.createQuery("select count(d) from Donante d where " + COINCIDE_DOCUMENTO, Long.class)
                .setParameter("tipo", tipo)
                .setParameter("detalle", detalle)
                .getSingleResult();
        return cantidad > 0;
    }

    @Override
    public Optional<Donante> buscarPorEmail(String email) {
        if (email == null) {
            return Optional.empty();
        }
        return em.createQuery("select distinct d from Donante d join d.persona.contactos c"
                        + " where c.tipo = :tipo and lower(c.detalle) = lower(:email)", Donante.class)
                .setParameter("tipo", TipoContacto.MAIL)
                .setParameter("email", email)
                .getResultList().stream().findFirst();
    }

    @Override
    public Optional<Donante> buscarPorUsuario(String idUsuario) {
        if (idUsuario == null) {
            return Optional.empty();
        }
        return em.createQuery("select d from Donante d where d.persona.idUsuario = :idUsuario", Donante.class)
                .setParameter("idUsuario", idUsuario)
                .getResultList().stream().findFirst();
    }

    @Override
    public List<Donante> buscarInactivosSinNotificar(int dias) {
        LocalDate limite = LocalDate.now().minusDays(dias);
        return em.createQuery("select d from Donante d"
                        + " where d.notificadoPorInactividad = false and d.ultimaInteraccion <= :limite"
                        + " order by d.id", Donante.class)
                .setParameter("limite", limite)
                .getResultList();
    }

    @Override
    public Optional<PersonaHumana> buscarPersonaHumana(TipoDocumento tipo, String detalle) {
        if (tipo == null || detalle == null) {
            return Optional.empty();
        }
        return em.createQuery("select p from PersonaHumana p where p.documento.tipo = :tipo"
                        + " and lower(p.documento.detalle) = lower(:detalle) and " + ES_DONANTE_O_REPRESENTANTE
                        + " order by p.id", PersonaHumana.class)
                .setParameter("tipo", tipo)
                .setParameter("detalle", detalle)
                .setMaxResults(1)
                .getResultList().stream().findFirst();
    }

    @Override
    public Optional<PersonaHumana> buscarPersonaHumanaPorNumeroDocumento(String detalle) {
        if (detalle == null) {
            return Optional.empty();
        }
        return em.createQuery("select p from PersonaHumana p where lower(p.documento.detalle) = lower(:detalle)"
                        + " and " + ES_DONANTE_O_REPRESENTANTE + " order by p.id", PersonaHumana.class)
                .setParameter("detalle", detalle)
                .setMaxResults(1)
                .getResultList().stream().findFirst();
    }
}
