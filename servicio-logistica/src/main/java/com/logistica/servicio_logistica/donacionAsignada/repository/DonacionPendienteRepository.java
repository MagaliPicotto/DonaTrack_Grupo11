package com.logistica.servicio_logistica.donacionAsignada.repository;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.logistica.servicio_logistica.donacionAsignada.models.DonacionPendiente;

public interface DonacionPendienteRepository extends MongoRepository<DonacionPendiente, String> {
}
