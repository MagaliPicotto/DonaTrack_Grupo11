package com.logistica.servicio_logistica.donacionAsignada.repository;

import com.logistica.servicio_logistica.donacionAsignada.models.HistorialDonaciones;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface HistorialDonacionesRepository extends MongoRepository<HistorialDonaciones, String> {

    // Buscar historiales por una fecha específica
    List<HistorialDonaciones> findByFecha(LocalDate fecha);
}