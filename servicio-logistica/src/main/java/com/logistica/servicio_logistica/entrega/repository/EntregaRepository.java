package com.logistica.servicio_logistica.entrega.repository;

import com.logistica.servicio_logistica.entrega.models.Entrega;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface EntregaRepository extends MongoRepository<Entrega, String> {

    // Buscar entregas por su cuadrante
    List<Entrega> findByCuadrante(Integer cuadrante);

    // Buscar entregas que ya hayan sido enrutadas o estén pendientes de enrutar
    List<Entrega> findByEnrutada(boolean enrutada);

    // Buscar entregas por fecha de entrega programada
    List<Entrega> findByFechaEntrega(LocalDate fechaEntrega);
}