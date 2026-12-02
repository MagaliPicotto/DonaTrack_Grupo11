package com.logistica.servicio_logistica.camion.services;

import java.util.List;
import java.util.Objects;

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
        String patente = camion.getPatente();
        Objects.requireNonNull(patente, "El camión debe tener patente");
        if (camionRepository.existsById(patente)) {
            throw new IllegalStateException(
                "Ya existe un camión con la patente " + patente
            );
        }
        return camionRepository.save(camion);
    }

    // Para actualizar un camión que ya existe (agregarCamion rechaza patentes repetidas).
    public Camion guardarCamion(Camion camion) {
        Objects.requireNonNull(camion, "El camión no puede ser null");
        return camionRepository.save(camion);
    }


    public void eliminarCamion(String patente) {
        camionRepository.deleteByPatente(patente);
    }

    public List<Camion> getCamiones() { return camionRepository.findAll(); }

    /** Camiones que puede manejar un chofer. */
    public List<Camion> camionesDeChofer(String idChofer) {
        return idChofer == null || idChofer.isBlank() ? List.of() : camionRepository.findByIdsChoferes(idChofer);
    }
}