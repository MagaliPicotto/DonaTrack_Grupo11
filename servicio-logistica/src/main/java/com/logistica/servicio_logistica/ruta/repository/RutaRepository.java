package com.logistica.servicio_logistica.ruta.repository;
import com.logistica.servicio_logistica.ruta.models.Ruta;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface RutaRepository extends MongoRepository<Ruta, String> {
    // Buscar rutas asignadas a un camión específico mediante su patente
    List<Ruta> findByPatenteCamion(String patenteCamion);

    // Buscar rutas que coincidan con una fecha determinada
    List<Ruta> findByFecha(LocalDate fecha);

    // Buscar rutas por camión y fecha
    List<Ruta> findByPatenteCamionAndFecha(String patenteCamion, LocalDate fecha);
}