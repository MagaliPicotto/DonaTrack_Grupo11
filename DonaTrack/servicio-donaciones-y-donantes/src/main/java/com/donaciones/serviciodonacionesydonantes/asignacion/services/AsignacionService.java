package com.donaciones.serviciodonacionesydonantes.asignacion.services;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.AlgoritmoAsignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.AsignacionesPosibles;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.CompatibilidadSemantica;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.OpcionEntidad;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.Prioridad;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.models.donacionModel.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.plugins.NotificacionClient;
import com.donaciones.serviciodonacionesydonantes.services.GestorDonacionesService;
import com.donaciones.serviciodonacionesydonantes.persona.models.Contacto;

@Service
public class AsignacionService {
    private List<AsignacionesPosibles> asignacionesPosibles;
    private List<Asignacion> asignacionesRealizadas;
    private NotificacionClient notificador;
    private List<AlgoritmoAsignacion> algoritmos;
    private final GestorDonacionesService gestorDonaciones;

    public AsignacionService(List<AsignacionesPosibles> asignacionesPosibles, List<Asignacion> asignacionesRealizadas) {
        this.asignacionesPosibles = asignacionesPosibles;
        this.asignacionesRealizadas = asignacionesRealizadas;
        this.notificador = new NotificacionClient();
        this.gestorDonaciones = new GestorDonacionesService();

        this.algoritmos = new ArrayList<>(algoritmos);
        this.algoritmos.add(new Prioridad(this));
        this.algoritmos.add(new CompatibilidadSemantica());
    }

    public void agregarAsignacionesPosibles() {
        LocalDateTime inicio = LocalDateTime.now().minusDays(1).withHour(0).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime fin = LocalDateTime.now().minusDays(1).withHour(23).withMinute(59).withSecond(59).withNano(999999999);

        List<DonacionIndependiente> donacionesUltDia = gestorDonaciones.obtenerDonacionesPorFecha(inicio, fin);

        for (DonacionIndependiente donacion : donacionesUltDia) {
            AsignacionesPosibles asignacion = new AsignacionesPosibles(donacion, algoritmos, asignacionesPosibles.size() + 1);
            this.asignacionesPosibles.add(asignacion);
        }
    }

    public void asignarDonacion(int idAsigPos, int indexEntidad) {
        AsignacionesPosibles seleccionado = this.asignacionesPosibles.stream()
            .filter(a -> a.getId() == idAsigPos)
            .findFirst()
            .orElse(null);

        if (seleccionado == null) {
            throw new IllegalArgumentException("No se encontró la asignación con el ID proporcionado.");
        }

        else {
            OpcionEntidad opcion = seleccionado.obtenerOpcionEntidad(indexEntidad);

            Asignacion nuevaAsignacion = new Asignacion(seleccionado.getDonacion(), opcion.getEntidad(), opcion.getNecesidad());
            this.asignacionesRealizadas.add(nuevaAsignacion);

            notificarAsignacion(seleccionado.getDonacion(), opcion.getEntidad());
        }
    }

    public List<AsignacionesPosibles> obtenerAsignacionesPosiblesDonacion(String idDonante) {
        return this.asignacionesPosibles.stream()
            .filter(a -> a.getDonacion().getDonacion().getDonante().getId().equals(idDonante))
            .toList();
    }

    public List<AlgoritmoAsignacion> getAlgoritmos() {
        return algoritmos;
    }

    public void agregarAlgoritmo(AlgoritmoAsignacion algoritmo) {
        this.algoritmos.add(algoritmo);
    }

    private void notificarAsignacion(DonacionIndependiente donacion, EntidadBeneficiaria entidad) {
        Contacto contactoEntidad = entidad.getPersonaJuridica().obtenerContactoPredeterminado();
        Contacto contactoDonante = donacion.getDonacion().getDonante().getPersona().obtenerContactoPredeterminado();

        String subcategoria = donacion.getCriterioSegmentacion().getSubcategoria().getNombre();

        String mensajeEntidad = "Se ha asignado una donación de " + subcategoria + " a su entidad.";
        String mensajeDonante = "Su donación de " + subcategoria + " ha sido asignada a " + entidad.getPersonaJuridica().getRazonSocial() + ".";

        this.notificador.enviarNotificacion(contactoEntidad, mensajeEntidad);
        this.notificador.enviarNotificacion(contactoDonante, mensajeDonante);
    }

    public void cargarFotos() {
        // TODO: implementar lógica
    }

    public int obtenerCantAsignaciones(EntidadBeneficiaria entidad, Integer mesesAtras) {
        final LocalDateTime fechaLimite = mesesAtras != null ?
            LocalDateTime.now().minusMonths(mesesAtras) : null;

        return (int) asignacionesRealizadas.stream()
            .filter(asignacion -> asignacion.getEntidad().equals(entidad) &&
                    (fechaLimite == null || asignacion.getFecha().isAfter(fechaLimite)))
            .count();
    }

    public List<AsignacionesPosibles> getAsignacionesPosibles() {
        return this.asignacionesPosibles;
    }

    public void setAsignacionesPosibles(List<AsignacionesPosibles> asignacionesPosibles) {
        this.asignacionesPosibles = asignacionesPosibles;
    }

    public List<Asignacion> getAsignacionesRealizadas() {
        return this.asignacionesRealizadas;
    }

    public void setAsignacionesRealizadas(List<Asignacion> asignacionesRealizadas) {
        this.asignacionesRealizadas = asignacionesRealizadas;
    }

    public void setAlgoritmos(List<AlgoritmoAsignacion> algoritmos) {
        this.algoritmos = algoritmos;
    }
}