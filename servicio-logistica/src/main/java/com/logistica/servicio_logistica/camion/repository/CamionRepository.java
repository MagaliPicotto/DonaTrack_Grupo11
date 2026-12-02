package com.logistica.servicio_logistica.camion.repository;

import java.util.Optional;
import com.logistica.servicio_logistica.camion.models.Camion;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface CamionRepository extends MongoRepository<Camion, String> {

    // Buscar camiones que esten disponibles
       List<Camion> findByDisponible(boolean disponible);

    // Camiones en los que está habilitado un chofer (ids_choferes contiene ese id)
       List<Camion> findByIdsChoferes(String idChofer);

    //opcional porque puede que no exista un camion con esa patente
       Optional<Camion> findByPatente(String patente);

    // Eliminacion por patente
       void deleteByPatente(String patente);
}