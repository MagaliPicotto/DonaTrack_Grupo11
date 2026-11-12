package com.logistica.servicio_logistica.entrega.services;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.logistica.servicio_logistica.donacionAsignada.models.Direccion;
import com.logistica.servicio_logistica.donacionAsignada.models.DonacionAsignada;
import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.entrega.models.Estado;
import com.logistica.servicio_logistica.entrega.repository.EntregaRepository;

@Service
public class GestorEntregas {
    private final EntregaRepository entregaRepository;
    private final SelectorCuadrante selectorCuadrante;

    public GestorEntregas(EntregaRepository entregaRepository, SelectorCuadrante selectorCuadrante) {
        this.entregaRepository = entregaRepository;
        this.selectorCuadrante = selectorCuadrante;
    }

    public Entrega agregarEntrega(List<DonacionAsignada> carga, Direccion direccionEntrega) {
        Integer cuadrante = selectorCuadrante.seleccionarCuadrante(
            direccionEntrega.getLatitud(), direccionEntrega.getLongitud());
        Entrega entrega = new Entrega(carga, direccionEntrega, cuadrante);
        return entregaRepository.save(entrega);
    }

    public List<Entrega> getEntregas() {
        return entregaRepository.findAll();
    }

    public Entrega buscarEntregaPorId(String id) {
        return entregaRepository.findById(id).orElse(null);
    }

 /*  public List<Entrega> buscarEntregasPendientes() {
        List<Entrega> entregasPendientes = new ArrayList<>();

        for (Entrega entrega : entregas) {
            if (entrega.estaParaEntregar()) {
                entregasPendientes.add(entrega);
            }
        }   return entregasPendientes;  } */

    public List<Entrega> buscarEntregasPendientes() {
        // Podríamos filtrar con el repositorio o usar stream sobre todas las entregas 
        // para evaluar la lógica de negocio "estaParaEntregar()" de la clase Entrega.
        return entregaRepository.findAll().stream()
                .filter(Entrega::estaParaEntregar)
                .toList();
    }

    public List<Entrega> buscarPorEstadoActual(Estado estado) {
        return entregaRepository.findAll().stream()
                .filter(entrega -> entrega.getEstadoActual() == estado)
                .toList();
    }

    // Si la donación está en varias entregas, devuelve la de estado más reciente (en empate, la última encontrada).
    public Entrega buscarEntregaDeDonacion(UUID idDonacion) {
        Comparator<Entrega> porFechaDeEstado = Comparator.comparing(
            Entrega::getFechaUltimoEstado, Comparator.nullsFirst(Comparator.<LocalDate>naturalOrder()));

        return entregaRepository.findByCargaId(idDonacion).stream()
                .reduce((a, b) -> porFechaDeEstado.compare(a, b) > 0 ? a : b)
                .orElse(null);
    }

    public List<Entrega> buscarEntregasEnrutadas() {
       return entregaRepository.findByEnrutada(true);
    }

    public Entrega guardarEntrega(Entrega entrega) {
        return entregaRepository.save(entrega);
    }

}
