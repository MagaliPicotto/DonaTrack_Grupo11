package com.donaciones.serviciodonacionesydonantes.logistica.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.logistica.models.Camion;
import com.donaciones.serviciodonacionesydonantes.logistica.models.Entrega;
import com.donaciones.serviciodonacionesydonantes.logistica.request.CrearEntregaRequest;
import com.donaciones.serviciodonacionesydonantes.models.donacionModel.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.persona.models.Direccion;

@Service
public class EntregaService {

    private List<Entrega> entregas;
    private List<DonacionIndependiente> donaciones;
    private List<Camion> camionesDisponibles;

    public EntregaService(List<DonacionIndependiente> donaciones, List<Camion> camionesDisponibles) {
        this.donaciones = donaciones;
        this.camionesDisponibles = camionesDisponibles;
    }

    public void asignarDestinos(Direccion destino) {
        // TODO: implementar lógica
    }

    public void agregarDonacion(DonacionIndependiente donacion, Long idEntrega) {
        Entrega entrega = buscarEntregaPorId(idEntrega);
        if (entrega == null) {
            throw new IllegalArgumentException("No se encontró la entrega con id: " + idEntrega);
        }
        entrega.agregarDoancion(donacion);
    }

    private Entrega buscarEntregaPorId(Long idEntrega) {
        return entregas.stream()
            .filter(e -> e.getId().equals(idEntrega))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("No se encontró la entrega con id: " + idEntrega));

    }

    public Entrega crearEntrega(CrearEntregaRequest request) {
    Camion camion = buscarCamionPorPatente(request.getIdCamion());
    EntidadBeneficiaria entidadDestino = obtenerEntidadPorId(request.getIdEntidadDestino());

    Entrega nuevaEntrega = new Entrega(
            (long) (entregas.size() + 1),
            request.getFechaEntrega(),
            camion,
            request.getDireccion(),
            request.getCargaInicial(),
            entidadDestino
    );
    this.entregas.add(nuevaEntrega);
    return nuevaEntrega;
}

    private Camion buscarCamionPorPatente(int patente) {
        return camionesDisponibles.stream()
                .filter(c -> c.getPatente() == patente)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el camión con patente: " + patente));
    }

    private EntidadBeneficiaria obtenerEntidadPorId(Long idEntidad) {
                
        // REVISAR PQ NO SE SI VA ↑↑↑   !!!!!!!!!!!!!!!!

        return null;
    }

    public void agregarCamion(Camion camion) {
    this.camionesDisponibles.add(camion);
    }

    public void eliminarCamion(int patente) {
        camionesDisponibles.removeIf(c -> c.getPatente() == patente);
    }



    public List<Entrega> getEntregas() { return this.entregas; }

    public List<DonacionIndependiente> getDonaciones() { return this.donaciones; }

    public List<Camion> getCamionesDisponibles() { return this.camionesDisponibles; }

    
}
