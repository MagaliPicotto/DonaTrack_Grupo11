package com.donaciones.serviciodonacionesydonantes.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.donaciones.serviciodonacionesydonantes.dto.NotificacionDto;

@Service
public class NotificacionClient {

    private final RestTemplate restTemplate;
    private final String url;

    public NotificacionClient(@Value("${app.notificaciones.url}") String url) {
        this.restTemplate = new RestTemplate();
        this.url = url;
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
