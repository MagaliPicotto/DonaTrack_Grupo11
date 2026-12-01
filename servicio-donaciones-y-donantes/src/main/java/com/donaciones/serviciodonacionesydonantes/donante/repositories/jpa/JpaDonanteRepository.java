package com.donaciones.serviciodonacionesydonantes.donante.repositories.jpa;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.donaciones.dto.OrdenListado;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.donante.repositories.DonanteRepository;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoContacto;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoPersona;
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
    public List<Donante> buscarPagina(String texto, TipoPersona tipo, Boolean bajas, OrdenListado orden, int pagina,
            int tamanio) {
        // Las uniones con humana y jurídica son para poder ordenar por nombre (cada donante tiene una sola de las dos).
        var consulta = em.createQuery("select d from Donante d"
                + " left join PersonaHumana h on h.id = d.persona.id left join PersonaJuridica j on j.id = d.persona.id"
                + filtroBusqueda(texto, tipo, bajas)
                + OrdenListado.clausula(orden, ORDENES, NOMBRE + " asc", "d.id"), Donante.class);
        parametrosBusqueda(texto, tipo).forEach(consulta::setParameter);
        return consulta.setFirstResult(pagina * tamanio).setMaxResults(tamanio).getResultList();
    }

    @Override
    public long contar(String texto, TipoPersona tipo, Boolean bajas) {
        var consulta = em.createQuery("select count(d) from Donante d" + filtroBusqueda(texto, tipo, bajas), Long.class);
        parametrosBusqueda(texto, tipo).forEach(consulta::setParameter);
        return consulta.getSingleResult();
    }

    // Cada condición va solo si el filtro viene (Postgres no infiere el tipo de un parámetro null).
    private static final String NOMBRE = "lower(coalesce(j.razonSocial, concat(h.nombre, ' ', h.apellido)))";

    /** Campos por los que se puede ordenar (parámetro "orden" de la API). */
    private static final Map<String, String> ORDENES = Map.of(
        "nombre", NOMBRE,
        "documento", "d.persona.documento.detalle",
        "tipo", "d.persona.tipoPersona",
        "baja", "d.fechaBaja");

    private static String filtroBusqueda(String texto, TipoPersona tipo, Boolean bajas) {
        List<String> condiciones = new ArrayList<>();
        if (bajas == null) {
            condiciones.add("d.fechaBaja is null"); // por defecto solo los activos
        } else if (bajas) {
            condiciones.add("d.fechaBaja is not null");
        }
        if (texto != null) {
            condiciones.add("(lower(d.persona.documento.detalle) like :texto"
                + " or exists (select 1 from PersonaHumana h where h.id = d.persona.id"
                + "     and (lower(h.nombre) like :texto or lower(h.apellido) like :texto"
                + "          or lower(concat(h.nombre, ' ', h.apellido)) like :texto))"
                + " or exists (select 1 from PersonaJuridica j where j.id = d.persona.id"
                + "     and lower(j.razonSocial) like :texto))");
        }
        if (tipo != null) {
            condiciones.add("d.persona.tipoPersona = :tipoPersona");
        }
        return condiciones.isEmpty() ? "" : " where " + String.join(" and ", condiciones);
    }

    private static Map<String, Object> parametrosBusqueda(String texto, TipoPersona tipo) {
        Map<String, Object> parametros = new HashMap<>();
        if (texto != null) {
            parametros.put("texto", "%" + texto.toLowerCase() + "%");
        }
        if (tipo != null) {
            parametros.put("tipoPersona", tipo);
        }
        return parametros;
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
    public List<Donante> buscarInactivosSinNotificar(int dias) {
        LocalDate limite = LocalDate.now().minusDays(dias);
        return em.createQuery("select d from Donante d"
                        + " where d.notificadoPorInactividad = false and d.ultimaInteraccion <= :limite and d.fechaBaja is null"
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
