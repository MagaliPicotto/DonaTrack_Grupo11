package com.logistica.servicio_logistica.camion.services;

import java.util.List;

import org.springframework.stereotype.Service;
import com.logistica.servicio_logistica.camion.repository.CamionRepository;
import com.logistica.servicio_logistica.camion.models.Camion;

@Service
public class GestorCamiones{
    //private final List<Camion> camiones;
    private final CamionRepository camionRepository;

    public GestorCamiones(CamionRepository camionRepository) {
        this.camionRepository = camionRepository;
        //this.camiones = camiones;
    }

    public List<Camion> buscarCamionesDisponibles() {
        return camionRepository.findByDisponible(true);
    }

    public Camion buscarCamion(String patente) {
        return camionRepository.findByPatente(patente).orElse(null);
    }

    public Camion agregarCamion(Camion camion) {
        if (camionRepository.existsById(camion.getPatente())) {
            throw new IllegalStateException(
                "Ya existe un camión con la patente " + camion.getPatente()
            );
        }
        return camionRepository.save(camion);
}

    // Para actualizar un camión que ya existe (agregarCamion rechaza patentes repetidas).
    public Camion guardarCamion(Camion camion) {
        return camionRepository.save(camion);
    }


    public void eliminarCamion(String patente) {
        camionRepository.deleteByPatente(patente);
    }

    public List<Camion> getCamiones() { return camionRepository.findAll(); }
}