package com.donaciones.serviciodonacionesydonantes.asignacion.services;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.repositories.AsignacionRepository;
import com.donaciones.serviciodonacionesydonantes.bien.models.Bien;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.repositories.DonacionIndependienteRepository;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
import com.donaciones.serviciodonacionesydonantes.necesidad.repositories.NecesidadRepository;
import com.donaciones.serviciodonacionesydonantes.persona.models.Contacto;
import com.donaciones.serviciodonacionesydonantes.persona.models.Direccion;
import com.donaciones.serviciodonacionesydonantes.plugins.BrokerLogisticaClient;
import com.donaciones.serviciodonacionesydonantes.plugins.NotificacionClient;

/** Avisa a donante y entidad, y carga la logística. Lee los datos dentro de la transacción. */
@Service
public class AvisadorAsignacion {

    private final NotificacionClient notificaciones;
    private final BrokerLogisticaClient broker;
    private final AsignacionRepository asignaciones;
    private final DonacionIndependienteRepository donaciones;
    private final NecesidadRepository necesidades;

    public AvisadorAsignacion(
            NotificacionClient notificaciones,
            BrokerLogisticaClient broker,
            AsignacionRepository asignaciones,
            DonacionIndependienteRepository donaciones,
            NecesidadRepository necesidades
    ) {
        this.notificaciones = notificaciones;
        this.broker = broker;
        this.asignaciones = asignaciones;
        this.donaciones = donaciones;
        this.necesidades = necesidades;
    }

    @Transactional(readOnly = true)
    public void alAsignar(Asignacion asignacion) {
        DonacionIndependiente donacion = donaciones.buscarPorId(asignacion.getDonacion().getId()).orElseThrow();
        Necesidad necesidad = necesidades.buscarPorId(asignacion.getNecesidad().getId()).orElseThrow();
        EntidadBeneficiaria entidad = necesidad.entidadBeneficiaria();

        // Primero logística: si falla, no se avisa de una asignación que no se concretó.
        cargarEnLogistica(donacion, entidad);
        notificar(
                entidad,
                donacion,
                "Se ha realizado una asignación de la donación " + donacion.getId() + " para su necesidad " + necesidad.getId() + ".",
                "Se ha asignado su donación " + donacion.getId() + " a la entidad " + entidad.getPersonaJuridica().getRazonSocial() + "."
        );
    }

    @Transactional(readOnly = true)
    public void alEntregar(UUID idDonacion, LocalDateTime fechaHora, String camion) {
        asignaciones.buscarPorDonacion(idDonacion).ifPresent(asignacion -> {
            String comprobante = "Fecha: " + fechaHora.toLocalDate() + ", hora: " + fechaHora.toLocalTime() + ", camión: " + camion + ".";
            notificar(
                    asignacion.getEntidad(),
                    asignacion.getDonacion(),
                    "Se confirmó la entrega de la donación " + idDonacion + ". " + comprobante,
                    "Tu donación " + idDonacion + " fue entregada con éxito. " + comprobante
            );
        });
    }

    @Transactional(readOnly = true)
    public void alFallarEntrega(UUID idDonacion, String justificacion) {
        asignaciones.buscarPorDonacion(idDonacion).ifPresent(asignacion -> notificar(
                asignacion.getEntidad(),
                asignacion.getDonacion(),
                "No se pudo concretar la entrega de la donación " + idDonacion + ". Motivo: " + justificacion,
                "No se pudo concretar la entrega de tu donación " + idDonacion + ". Motivo: " + justificacion
        ));
    }

    private void notificar(EntidadBeneficiaria entidad, DonacionIndependiente donacion, String aLaEntidad, String alDonante) {
        Contacto contacto = entidad.getPersonaJuridica().obtenerContactoPredeterminado();
        notificaciones.enviarNotificacion(contacto, aLaEntidad);

        contacto = donacion.getDonacion().getDonante().getPersona().obtenerContactoPredeterminado();
        notificaciones.enviarNotificacion(contacto, alDonante);
    }

    private void cargarEnLogistica(DonacionIndependiente donacion, EntidadBeneficiaria entidad) {
        List<Bien> bienes = donacion.getBienes();
        float volumen = (float) bienes.stream().mapToDouble(bien -> bien.getVolumen() != null ? bien.getVolumen() : 0).sum();
        float peso = (float) bienes.stream().mapToDouble(bien -> bien.getPeso() != null ? bien.getPeso() : 0).sum();
        float altura = (float) bienes.stream().mapToDouble(bien -> bien.getAltura() != null ? bien.getAltura() : 0).max().orElse(0);
        Direccion direccionEntidad = entidad.getPersonaJuridica().getDireccion();

        broker.cargarAsignacion(donacion.getId(), volumen, altura, peso, direccionEntidad);
    }
}
