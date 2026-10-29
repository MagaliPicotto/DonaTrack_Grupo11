package com.logistica.servicio_logistica.camion.repository;

import java.util.Optional;
import com.logistica.servicio_logistica.camion.models.Camion;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CamionRepository extends MongoRepository<Camion, String> {

    // Buscar camiones que esten disponibles
       List<Camion> findByDisponible(boolean disponible);

    //opcional porque puede que no exista un camion con esa patente
       Optional<Camion> findByPatente(String patente);

    // Eliminacion por patente
       void deleteByPatente(String patente);
}