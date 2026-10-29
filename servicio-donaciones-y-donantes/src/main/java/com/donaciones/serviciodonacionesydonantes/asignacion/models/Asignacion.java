package com.donaciones.serviciodonacionesydonantes.asignacion.models;

import java.time.LocalDateTime;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.bien.models.Bien;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EnDeposito;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
import com.donaciones.serviciodonacionesydonantes.persona.models.Contacto;
import com.donaciones.serviciodonacionesydonantes.persona.models.Direccion;
import com.donaciones.serviciodonacionesydonantes.plugins.BrokerLogisticaClient;
import com.donaciones.serviciodonacionesydonantes.plugins.NotificacionClient;

public class Asignacion {
    private Integer id;
    private final DonacionIndependiente donacion;
    private final EntidadBeneficiaria entidad;
    private final LocalDateTime fecha;
    private final Necesidad necesidad;
    private final NotificacionClient notificacionClient;
    private final BrokerLogisticaClient brokerLogisticaClient;

    public Asignacion(
        DonacionIndependiente donacion,
        EntidadBeneficiaria entidad,
        Necesidad necesidad,
        NotificacionClient notificacionClient,
        BrokerLogisticaClient brokerLogisticaClient
    ) {
        this.donacion = donacion;
        this.entidad = entidad;
        this.fecha = LocalDateTime.now();
        this.necesidad = necesidad;
        this.notificacionClient = notificacionClient;
        this.brokerLogisticaClient = brokerLogisticaClient;

        this.marcarDonacionAsignada();
        this.notificarAsignacion();
        this.cargarAsignacionEnLogistica();
    }

    public Integer getId() {
        return this.id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public DonacionIndependiente getDonacion() {
        return this.donacion; 
    }

    public EntidadBeneficiaria getEntidad() {
        return this.entidad; 
    }

    public LocalDateTime getFecha() { 
        return this.fecha; 
    }

    public Necesidad getNecesidad(){
        return this.necesidad;
    }

    private void marcarDonacionAsignada() {
        if (!(this.donacion.estadoActual() instanceof EnDeposito enDeposito)) {
            throw new ConflictoException("La donación no está en depósito, no se puede asignar.");
        }
        enDeposito.asignar(this.donacion);
    }

    private void  notificarAsignacion() {
        Contacto contacto = this.entidad.getPersonaJuridica().obtenerContactoPredeterminado();
        String mensaje = "Se ha realizado una asignación de la donación " + this.donacion.getId() + " para su necesidad " + this.necesidad.getId() + ".";
        notificacionClient.enviarNotificacion(contacto, mensaje);

        contacto = this.donacion.getDonacion().getDonante().getPersona().obtenerContactoPredeterminado();
        mensaje = "Se ha asignado su donación " + this.donacion.getId() + " a la entidad " + this.entidad.getPersonaJuridica().getRazonSocial() + ".";
        notificacionClient.enviarNotificacion(contacto, mensaje);
    }

    public void notificarEntrega(LocalDateTime fechaHora, String camion) {
        String comprobante = "Fecha: " + fechaHora.toLocalDate() + ", hora: " + fechaHora.toLocalTime() + ", camión: " + camion + ".";

        Contacto contacto = this.entidad.getPersonaJuridica().obtenerContactoPredeterminado();
        String mensaje = "Se confirmó la entrega de la donación " + this.donacion.getId() + ". " + comprobante;
        notificacionClient.enviarNotificacion(contacto, mensaje);

        contacto = this.donacion.getDonacion().getDonante().getPersona().obtenerContactoPredeterminado();
        mensaje = "Tu donación " + this.donacion.getId() + " fue entregada con éxito. " + comprobante;
        notificacionClient.enviarNotificacion(contacto, mensaje);
    }

    public void notificarEntregaFallida(String justificacion) {
        Contacto contacto = this.entidad.getPersonaJuridica().obtenerContactoPredeterminado();
        String mensaje = "No se pudo concretar la entrega de la donación " + this.donacion.getId() + ". Motivo: " + justificacion;
        notificacionClient.enviarNotificacion(contacto, mensaje);

        contacto = this.donacion.getDonacion().getDonante().getPersona().obtenerContactoPredeterminado();
        mensaje = "No se pudo concretar la entrega de tu donación " + this.donacion.getId() + ". Motivo: " + justificacion;
        notificacionClient.enviarNotificacion(contacto, mensaje);
    }

    private void cargarAsignacionEnLogistica() {
        List<Bien> bienes = this.donacion.getBienes();

        int volumen = (int) bienes.stream().mapToDouble(bien -> bien.getVolumen() != null ? bien.getVolumen() : 0).sum();
        int peso = (int) bienes.stream().mapToDouble(bien -> bien.getPeso() != null ? bien.getPeso() : 0).sum();
        int altura = (int) bienes.stream().mapToDouble(bien -> bien.getAltura() != null ? bien.getAltura() : 0).max().orElse(0);

        Direccion direccionEntidad = this.entidad.getPersonaJuridica().getDireccion();

        brokerLogisticaClient.cargarAsignacion(this.donacion.getId(), volumen, altura, peso, direccionEntidad);
    }
}
