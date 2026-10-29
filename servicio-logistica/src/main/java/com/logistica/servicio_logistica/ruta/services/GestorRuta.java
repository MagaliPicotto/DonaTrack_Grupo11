package com.logistica.servicio_logistica.ruta.services;

import com.logistica.servicio_logistica.ruta.models.Ruta;
import com.logistica.servicio_logistica.ruta.repository.RutaRepository;
import java.util.List;
import java.time.LocalDate;

import org.springframework.stereotype.Service;

@Service
public class GestorRuta {

    private final RutaRepository rutaRepository;
    //private List<Ruta> rutas; ahora se obtiene directamente de la base de datos

    public GestorRuta(RutaRepository rutaRepository) {
        this.rutaRepository = rutaRepository;
    }

    public Ruta agregarRuta(Ruta ruta) {
        return rutaRepository.save(ruta);
    }

    public void agregarVariasRutas(List<Ruta> nuevasRutas) {
         rutaRepository.saveAll(nuevasRutas);
    }

    public Ruta obtenerRuta(String patente, LocalDate fecha) {
         List<Ruta> rutasEncontradas = rutaRepository.findByPatenteCamionAndFecha(patente, fecha);
        return rutasEncontradas.isEmpty() ? null : rutasEncontradas.get(0);
        }
    
    public List<Ruta> obtenerTodas() {
        return rutaRepository.findAll();
    }

    public void iniciar(Ruta ruta) {
    for (String idEntrega : ruta.getIdsEntregas()) {
        entregaRepository.findById(idEntrega).ifPresent(entrega -> {
            entrega.iniciarTraslado();
            entregaRepository.save(entrega);
        });
    }
}
}
