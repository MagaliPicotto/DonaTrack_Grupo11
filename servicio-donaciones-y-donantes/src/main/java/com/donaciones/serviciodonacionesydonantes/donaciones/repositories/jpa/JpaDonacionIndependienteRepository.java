package com.donaciones.serviciodonacionesydonantes.donaciones.repositories.jpa;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.donaciones.serviciodonacionesydonantes.bien.models.Bien;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.Donacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EstadoDonacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.TipoEstadoDonacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.repositories.DonacionIndependienteRepository;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.OrdenListado;
import com.donaciones.serviciodonacionesydonantes.donaciones.repositories.FiltroDonaciones;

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
        EstadoDonacion estado = segmento.estadoActual();
        DonacionIndependiente gestionado;
        if (segmento.getId() == null) {
            em.persist(segmento);
            gestionado = segmento;
        } else {
            gestionado = em.merge(segmento);
        }
        if (estado != null && estado.getId() == null) {
            estado.asignarDonacion(gestionado);
            em.persist(estado);
        }
        if (gestionado != segmento) {
            gestionado.adoptarEstadoPersistido(estado);
        }
        return gestionado;
    }

    private void reenganchar(DonacionIndependiente segmento) {
        Donacion donacion = segmento.getDonacion();
        if (donacion != null && donacion.getId() != null && !em.contains(donacion)) {
            segmento.setDonacion(em.getReference(Donacion.class, donacion.getId()));
        }
        for (Bien bien : segmento.getBienes()) {
            Subcategoria subcategoriaBien = bien.getSubCategoria();
            if (subcategoriaBien != null && subcategoriaBien.getId() != null && !em.contains(subcategoriaBien)) {
                // find y no getReference: el proxy de getReference no se puede leer al armar la respuesta (sin sesión).
                bien.setSubCategoria(em.find(Subcategoria.class, subcategoriaBien.getId()));
            }
        }
        if (!segmento.getBienes().isEmpty()) {
            segmento.copiarDatosDelBien(segmento.getBienes().get(0));
        }
    }

    /** Trae solo la fila más reciente. El resto del histórico queda en la tabla. */
    private void adoptarEstado(DonacionIndependiente segmento) {
        if (segmento.getId() == null || segmento.estadoActual() != null) {
            return;
        }
        List<EstadoDonacion> filas = em.createQuery(
                        "select e from EstadoDonacion e where e.donacion.id = :id order by e.fechaCambio desc",
                        EstadoDonacion.class)
                .setParameter("id", segmento.getId())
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
                        "select s from DonacionIndependiente s where s.donacion.fechaBaja is null order by s.id", DonacionIndependiente.class)
                .getResultList();
        segmentos.forEach(this::adoptarEstado);
        return segmentos;
    }

    @Override
    public List<DonacionIndependiente> listarPorDonante(
        UUID idDonante,
        LocalDate fechaDesde,
        LocalDate fechaHasta,
        TipoEstadoDonacion estado,
        String categoria,
        String subcategoria
    ) {
        if (idDonante == null) {
            return List.of();
        }
        return listar(FiltroDonaciones.delDonante(idDonante, fechaDesde, fechaHasta, estado, categoria, subcategoria));
    }

    @Override
    public List<DonacionIndependiente> listar(FiltroDonaciones filtro) {
        Condiciones condiciones = Condiciones.de(filtro);
        var consulta = em.createQuery(
            "select s from DonacionIndependiente s" + condiciones.where() + " order by s.donacion.fecha",
            DonacionIndependiente.class);
        condiciones.parametros().forEach(consulta::setParameter);
        List<DonacionIndependiente> segmentos = consulta.getResultList();
        segmentos.forEach(this::adoptarEstado);
        return segmentos;
    }

    @Override
    public List<DonacionIndependiente> buscar(FiltroDonaciones filtro, int pagina, int tamanio) {
        Condiciones condiciones = Condiciones.de(filtro);
        var consulta = em.createQuery(
            "select s from DonacionIndependiente s" + condiciones.where() + ordenPagina(filtro),
            DonacionIndependiente.class);
        condiciones.parametros().forEach(consulta::setParameter);
        List<DonacionIndependiente> segmentos = consulta
            .setFirstResult(pagina * tamanio)
            .setMaxResults(tamanio)
            .getResultList();
        segmentos.forEach(this::adoptarEstado);
        return segmentos;
    }

    @Override
    public long contar(FiltroDonaciones filtro) {
        Condiciones condiciones = Condiciones.de(filtro);
        var consulta = em.createQuery(
            "select count(s) from DonacionIndependiente s" + condiciones.where(), Long.class);
        condiciones.parametros().forEach(consulta::setParameter);
        return consulta.getSingleResult();
    }

    @Override
    public java.util.Map<UUID, com.donaciones.serviciodonacionesydonantes.donaciones.repositories.EntregasDeEntidad> entregasPorEntidad(
            java.util.Collection<UUID> idsEntidades) {
        java.util.Map<UUID, com.donaciones.serviciodonacionesydonantes.donaciones.repositories.EntregasDeEntidad> porEntidad =
            new java.util.HashMap<>();
        if (idsEntidades == null || idsEntidades.isEmpty()) {
            return porEntidad;
        }
        // Misma regla que el contador de antes (asignada a la entidad y hoy en ENTREGADO); la fecha es la del cambio a
        // ENTREGADO en el historial.
        List<Object[]> filas = em.createQuery(
                "select n.entidad.id, count(distinct s.id), max(e.fechaCambio) "
                    + "from Asignacion a join a.necesidad n join a.donacion s, EstadoDonacion e "
                    + "where e.donacion = s and type(e) = Entregado and s.tipoEstadoDonacion = :entregado "
                    + "and n.entidad.id in :ids group by n.entidad.id", Object[].class)
            .setParameter("entregado", com.donaciones.serviciodonacionesydonantes.donaciones.models.TipoEstadoDonacion.ENTREGADO)
            .setParameter("ids", idsEntidades)
            .getResultList();
        for (Object[] fila : filas) {
            java.time.LocalDateTime ultima = (java.time.LocalDateTime) fila[2];
            porEntidad.put((UUID) fila[0], new com.donaciones.serviciodonacionesydonantes.donaciones.repositories.EntregasDeEntidad(
                ((Number) fila[1]).longValue(), ultima == null ? null : ultima.toLocalDate()));
        }
        return porEntidad;
    }

    @Override
    public java.util.Map<java.time.YearMonth, Long> contarEntregadasPorMes(java.time.YearMonth desde, java.time.YearMonth hasta) {
        // La fecha de entrega es la del cambio a ENTREGADO en el historial (la misma regla que el filtro entregadaDesde).
        List<Object[]> filas = em.createQuery(
                "select extract(year from e.fechaCambio), extract(month from e.fechaCambio), count(distinct e.donacion) "
                    + "from EstadoDonacion e where type(e) = Entregado "
                    + "and e.fechaCambio >= :desde and e.fechaCambio < :hasta "
                    + "group by extract(year from e.fechaCambio), extract(month from e.fechaCambio)", Object[].class)
            .setParameter("desde", desde.atDay(1).atStartOfDay())
            .setParameter("hasta", hasta.plusMonths(1).atDay(1).atStartOfDay())
            .getResultList();
        java.util.Map<java.time.YearMonth, Long> porMes = new java.util.TreeMap<>();
        for (Object[] fila : filas) {
            porMes.put(java.time.YearMonth.of(((Number) fila[0]).intValue(), ((Number) fila[1]).intValue()),
                ((Number) fila[2]).longValue());
        }
        return porMes;
    }

    @Override
    @Transactional
    public void actualizarEstado(EstadoDonacion estado) {
        em.merge(estado);
    }

    @Override
    public List<EstadoDonacion> historial(UUID idDonacion) {
        return em.createQuery(
                "select e from EstadoDonacion e where e.donacion.id = :id order by e.fechaCambio",
                EstadoDonacion.class)
            .setParameter("id", idDonacion)
            .getResultList();
    }

    @Override
    public Map<UUID, List<EstadoDonacion>> historiales(java.util.Collection<UUID> idsDonaciones) {
        if (idsDonaciones == null || idsDonaciones.isEmpty()) {
            return Map.of();
        }
        Map<UUID, List<EstadoDonacion>> porDonacion = new HashMap<>();
        em.createQuery(
                "select e.donacion.id, e from EstadoDonacion e where e.donacion.id in :ids order by e.fechaCambio",
                Object[].class)
            .setParameter("ids", idsDonaciones)
            .getResultList()
            .forEach(fila -> porDonacion.computeIfAbsent((UUID) fila[0], id -> new ArrayList<>()).add((EstadoDonacion) fila[1]));
        return porDonacion;
    }

    /** Campos por los que se puede ordenar el listado (parámetro "orden" de la API). */
    private static final Map<String, String> ORDENES = Map.of(
        "fecha", "s.donacion.fecha",
        "descripcion", "lower(s.donacion.descripcion)",
        "categoria", "s.subcategoria.categoria.nombre",
        "vencimiento", "s.fechaVencimiento",
        "estado", "s.tipoEstadoDonacion");

    private static String ordenPagina(FiltroDonaciones filtro) {
        return OrdenListado.clausula(filtro == null ? null : filtro.orden(), ORDENES, "s.donacion.fecha desc", "s.id");
    }

    /**
     * Arma el where de un filtro. Cada condición se agrega solo si el filtro viene: con
     * ":desde is null" y desde == null, Postgres no puede inferir el tipo del parámetro y la consulta falla.
     */
    private record Condiciones(String where, Map<String, Object> parametros) {

        static Condiciones de(FiltroDonaciones filtro) {
            List<String> condiciones = new ArrayList<>();
            Map<String, Object> parametros = new HashMap<>();
            // Las donaciones dadas de baja (baja lógica de la donación original) no se tienen en cuenta.
            condiciones.add("s.donacion.fechaBaja is null");
            if (filtro == null) {
                return new Condiciones(" where " + condiciones.get(0), parametros);
            }
            agregar(condiciones, parametros, filtro.idDonante(), "s.donacion.donante.id = :idDonante", "idDonante");
            agregar(condiciones, parametros, filtro.idEntidad(),
                "exists (select a from Asignacion a where a.donacion = s and a.necesidad.entidad.id = :idEntidad)",
                "idEntidad");
            agregar(condiciones, parametros, filtro.estado(), "s.tipoEstadoDonacion = :estado", "estado");
            agregar(condiciones, parametros, filtro.categoria(), "s.subcategoria.categoria.nombre = :categoria", "categoria");
            agregar(condiciones, parametros, filtro.subcategoria(), "s.subcategoria.nombre = :subcategoria", "subcategoria");
            agregar(condiciones, parametros, filtro.fechaDesde(), "s.donacion.fecha >= :fechaDesde", "fechaDesde");
            agregar(condiciones, parametros, filtro.fechaHasta(), "s.donacion.fecha <= :fechaHasta", "fechaHasta");
            agregar(condiciones, parametros, filtro.vencimientoDesde(), "s.fechaVencimiento >= :vencimientoDesde",
                "vencimientoDesde");
            agregar(condiciones, parametros, filtro.vencimientoHasta(), "s.fechaVencimiento <= :vencimientoHasta",
                "vencimientoHasta");
            if (filtro.sinVencimiento() != null) {
                condiciones.add(filtro.sinVencimiento() ? "s.fechaVencimiento is null" : "s.fechaVencimiento is not null");
            }
            if (filtro.ids() != null && !filtro.ids().isEmpty()) {
                condiciones.add("s.id in :ids");
                parametros.put("ids", filtro.ids());
            }

            if (filtro.entregadaDesde() != null || filtro.entregadaHasta() != null) {
                // La fecha de entrega es la del cambio a ENTREGADO en el historial de estados.
                StringBuilder entregada = new StringBuilder(
                    "exists (select e from EstadoDonacion e where e.donacion = s and type(e) = Entregado");
                if (filtro.entregadaDesde() != null) {
                    entregada.append(" and e.fechaCambio >= :entregadaDesde");
                    parametros.put("entregadaDesde", filtro.entregadaDesde().atStartOfDay());
                }
                if (filtro.entregadaHasta() != null) {
                    entregada.append(" and e.fechaCambio < :entregadaHasta");
                    parametros.put("entregadaHasta", filtro.entregadaHasta().plusDays(1).atStartOfDay());
                }
                condiciones.add(entregada.append(")").toString());
            }

            String where = condiciones.isEmpty() ? "" : " where " + String.join(" and ", condiciones);
            return new Condiciones(where, parametros);
        }

        private static void agregar(
            List<String> condiciones, Map<String, Object> parametros, Object valor, String condicion, String nombre
        ) {
            if (valor != null) {
                condiciones.add(condicion);
                parametros.put(nombre, valor);
            }
        }
    }
}
