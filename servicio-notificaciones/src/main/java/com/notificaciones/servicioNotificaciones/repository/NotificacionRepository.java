package com.notificaciones.servicioNotificaciones.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.notificaciones.servicioNotificaciones.models.EstadoNotificacion;
import com.notificaciones.servicioNotificaciones.models.Notificacion;

public interface NotificacionRepository extends JpaRepository<Notificacion, Long> {
    List<Notificacion> findByEstado(EstadoNotificacion estado);
}
