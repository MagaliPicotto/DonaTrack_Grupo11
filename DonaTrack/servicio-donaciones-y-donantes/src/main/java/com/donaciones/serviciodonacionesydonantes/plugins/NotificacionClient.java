package com.donaciones.serviciodonacionesydonantes.plugins;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.donaciones.serviciodonacionesydonantes.persona.models.Contacto;
import com.donaciones.serviciodonacionesydonantes.plugins.dto.NotificadorDTO;

@Service
public class NotificacionClient {

    private final RestTemplate restTemplate;

    @Value("${app.notificaciones.url}")
    private String url;

    public NotificacionClient() {
        this.restTemplate = new RestTemplate();
    }

    public void enviarNotificacion(Contacto contacto, String mensaje) {
        String endpoint = url + "/notificaciones";
        String tipoContacto;

        switch (contacto.getTipo()) {
            case MAIL -> tipoContacto = "EMAIL";
            case WHATSAPP -> tipoContacto = "WHATSAPP";
            case SMS -> tipoContacto = "SMS";
            default -> throw new IllegalArgumentException("Tipo de contacto no soportado: " + contacto.getTipo());
        }
        
        NotificadorDTO requestBody = new NotificadorDTO(tipoContacto, contacto.getDetalle(), mensaje);

        try {
            restTemplate.postForEntity(endpoint, requestBody, Void.class);
        } catch (org.springframework.web.client.RestClientException e) {
            System.err.println("Error al enviar notificación al servicio de notificaciones: " + e.getMessage());
            throw new RuntimeException("No se pudo enviar la notificación", e);
        }
    }
}
