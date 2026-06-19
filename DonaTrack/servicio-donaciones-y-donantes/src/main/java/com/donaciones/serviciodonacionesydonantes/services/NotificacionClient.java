package com.donaciones.serviciodonacionesydonantes.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.donaciones.serviciodonacionesydonantes.dto.NotificacionDto;

@Service
public class NotificacionClient {

    private final RestTemplate restTemplate;

    @Value("${app.notificaciones.url}")
    private String url;

    public NotificacionClient() {
        this.restTemplate = new RestTemplate();
    }

    public void enviarNotificacion(Long idDestinatario, String mensaje) {
        String endpoint = url + "/notificaciones";
        
        NotificacionDto requestBody = new NotificacionDto(idDestinatario, mensaje);

        try {
            restTemplate.postForEntity(endpoint, requestBody, Void.class);
        } catch (Exception e) {
            System.err.println("Error al enviar notificación al servicio de notificaciones: " + e.getMessage());
            throw new RuntimeException("No se pudo enviar la notificación", e);
        }
    }
}
