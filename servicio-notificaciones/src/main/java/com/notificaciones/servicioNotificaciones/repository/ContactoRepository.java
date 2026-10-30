package com.notificaciones.servicioNotificaciones.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.notificaciones.servicioNotificaciones.models.Contacto;
import com.notificaciones.servicioNotificaciones.models.TipoContacto;

public interface ContactoRepository extends JpaRepository<Contacto, Long> {
    Optional<Contacto> findByTipoAndDetalle(TipoContacto tipo, String detalle);
}
