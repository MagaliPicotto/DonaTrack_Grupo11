package com.donaciones.serviciodonacionesydonantes.asignacion.models;

import java.time.LocalDateTime;

import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
import com.donaciones.serviciodonacionesydonantes.persona.models.Contacto;
import com.donaciones.serviciodonacionesydonantes.persona.models.Direccion;
import com.donaciones.serviciodonacionesydonantes.plugins.BrokerLogisticaClient;
import com.donaciones.serviciodonacionesydonantes.plugins.NotificacionClient;

public class Asignacion {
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

        this.notificarAsignacion();
        this.cargarAsignacionEnLogistica();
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

    private void  notificarAsignacion() {
        Contacto contacto = this.entidad.getPersonaJuridica().obtenerContactoPredeterminado();
        String mensaje = "Se ha realizado una asignación de la donación " + this.donacion.getId() + " para su necesidad " + this.necesidad.getId() + ".";
        notificacionClient.enviarNotificacion(contacto, mensaje);

        contacto = this.donacion.getDonacion().getDonante().getPersona().obtenerContactoPredeterminado();
        mensaje = "Se ha asignado su donación " + this.donacion.getId() + " a la entidad " + this.entidad.getPersonaJuridica().getRazonSocial() + ".";
        notificacionClient.enviarNotificacion(contacto, mensaje);
    }

    private void cargarAsignacionEnLogistica() {
        // TODO: Implementar la lógica para cargar la asignación en el servicio de logística
        int volumen = 100;
        int altura = 50;
        int peso = 20;

        Direccion direccionEntidad = this.entidad.getPersonaJuridica().getDireccion();

        brokerLogisticaClient.cargarAsignacion(volumen, altura, peso, direccionEntidad);
    }
}
