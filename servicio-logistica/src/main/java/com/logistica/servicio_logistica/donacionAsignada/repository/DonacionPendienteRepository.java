package com.logistica.servicio_logistica.donacionAsignada.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import com.logistica.servicio_logistica.donacionAsignada.models.DonacionPendiente;

@Repository
public interface DonacionPendienteRepository extends MongoRepository<DonacionPendiente, String> {
}
