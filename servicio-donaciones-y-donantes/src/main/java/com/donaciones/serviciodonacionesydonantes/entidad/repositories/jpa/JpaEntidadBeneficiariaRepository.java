package com.donaciones.serviciodonacionesydonantes.entidad.repositories.jpa;

import java.util.List;

import com.donaciones.serviciodonacionesydonantes.donaciones.dto.OrdenListado;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.entidad.repositories.EntidadBeneficiariaRepository;
import com.donaciones.serviciodonacionesydonantes.persona.repositories.PersonaJuridicaRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Repository
@Transactional(readOnly = true)
public class JpaEntidadBeneficiariaRepository implements EntidadBeneficiariaRepository {

    @PersistenceContext
    private EntityManager em;

    private final PersonaJuridicaRepository personaJuridicaRepository;

    public JpaEntidadBeneficiariaRepository(PersonaJuridicaRepository personaJuridicaRepository) {
        this.personaJuridicaRepository = personaJuridicaRepository;
    }

    @Override
    @Transactional
    public EntidadBeneficiaria guardar(EntidadBeneficiaria entidad) {
        // La persona va primero: resuelve la dirección contra el catálogo y queda con su id.
        personaJuridicaRepository.guardar(entidad.getPersonaJuridica());
        // merge y no persist: el id de la entidad se asigna en el dominio (UUID), no al insertar.
        return em.merge(entidad);
    }

    @Override
    public Optional<EntidadBeneficiaria> buscarPorId(UUID id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(em.find(EntidadBeneficiaria.class, id));
    }

    @Override
    public List<EntidadBeneficiaria> buscarTodas() {
        return em.createQuery("select e from EntidadBeneficiaria e order by e.id", EntidadBeneficiaria.class)
                .getResultList();
    }

    @Override
    public List<EntidadBeneficiaria> buscarPagina(String texto, Boolean bajas, OrdenListado orden, int pagina, int tamanio) {
        var consulta = em.createQuery(
                "select e" + DESDE_BUSQUEDA + filtroTexto(texto, bajas) + OrdenListado.clausula(orden, ORDENES, "lower(p.razonSocial) asc", "e.id"),
                EntidadBeneficiaria.class);
        if (texto != null) {
            consulta.setParameter("texto", "%" + texto.toLowerCase() + "%");
        }
        return consulta.setFirstResult(pagina * tamanio).setMaxResults(tamanio).getResultList();
    }

    @Override
    public long contar(String texto, Boolean bajas) {
        var consulta = em.createQuery("select count(e)" + DESDE_BUSQUEDA + filtroTexto(texto, bajas), Long.class);
        if (texto != null) {
            consulta.setParameter("texto", "%" + texto.toLowerCase() + "%");
        }
        return consulta.getSingleResult();
    }

    // left join: una dirección sin ciudad no debe sacar a la entidad del listado.
    /** Campos por los que se puede ordenar (parámetro "orden" de la API). */
    private static final java.util.Map<String, String> ORDENES = java.util.Map.of(
            "nombre", "lower(p.razonSocial)",
            "tipo", "p.tipoJuridico",
            "ciudad", "c.nombre");

    private static final String DESDE_BUSQUEDA = " from EntidadBeneficiaria e join e.personaJuridica p"
            + " left join p.direccion d left join d.ciudad c";

    // Por defecto las dadas de baja (baja lógica) no se listan.
    private static String filtroTexto(String texto, Boolean bajas) {
        String estado = bajas == null ? "e.fechaBaja is null" : (bajas ? "e.fechaBaja is not null" : "e.id is not null");
        return " where " + estado + (texto == null ? "" : " and (lower(p.razonSocial) like :texto"
                + " or lower(p.rubro) like :texto or lower(c.nombre) like :texto)");
    }

    @Override
    public Optional<EntidadBeneficiaria> buscarPorCuit(String cuit) {
        if (cuit == null) {
            return Optional.empty();
        }
        return em.createQuery("select e from EntidadBeneficiaria e"
                        + " where lower(e.personaJuridica.documento.detalle) = lower(:cuit) order by e.id",
                        EntidadBeneficiaria.class)
                .setParameter("cuit", cuit)
                .setMaxResults(1)
                .getResultList().stream().findFirst();
    }

    @Override
    public Optional<EntidadBeneficiaria> buscarPorIdPersona(UUID idPersona) {
        if (idPersona == null) {
            return Optional.empty();
        }
        return em.createQuery("select e from EntidadBeneficiaria e where e.personaJuridica.id = :id",
                        EntidadBeneficiaria.class)
                .setParameter("id", idPersona)
                .setMaxResults(1)
                .getResultList().stream().findFirst();
    }

    @Override
    public boolean existePorCuit(String cuit, UUID idExcluido) {
        if (cuit == null) {
            return false;
        }
        Long cantidad = em.createQuery("select count(e) from EntidadBeneficiaria e"
                        + " where lower(e.personaJuridica.documento.detalle) = lower(:cuit)"
                        + " and (:idExcluido is null or e.id <> :idExcluido)", Long.class)
                .setParameter("cuit", cuit)
                .setParameter("idExcluido", idExcluido)
                .getSingleResult();
        return cantidad > 0;
    }

    @Override
    @Transactional
    public void eliminar(EntidadBeneficiaria entidad) {
        em.remove(em.contains(entidad) ? entidad : em.merge(entidad));
    }

    @Override
    @Transactional
    public boolean eliminarPorId(UUID id) {
        Optional<EntidadBeneficiaria> entidad = buscarPorId(id);
        entidad.ifPresent(em::remove);
        return entidad.isPresent();
    }
}
