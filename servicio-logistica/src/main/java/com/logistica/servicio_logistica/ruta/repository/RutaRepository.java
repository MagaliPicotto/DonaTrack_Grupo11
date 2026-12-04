package com.logistica.servicio_logistica.ruta.repository;
import com.logistica.servicio_logistica.ruta.models.Ruta;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDate;
import java.util.List;

public interface RutaRepository extends MongoRepository<Ruta, String> {
    // Buscar rutas asignadas a un camión específico mediante su patente
    List<Ruta> findByPatenteCamion(String patenteCamion);

    // Buscar rutas que coincidan con una fecha determinada
    List<Ruta> findByFecha(LocalDate fecha);

    // Buscar rutas por camión y fecha
    List<Ruta> findByPatenteCamionAndFecha(String patenteCamion, LocalDate fecha);

    // Rutas que llevan esa entrega (una entrega devuelta al depósito vuelve a salir en la ruta de otro día).
    List<Ruta> findByIdsEntregas(String idEntrega);
}