package com.logistica.servicio_logistica.ruta.services;

import com.logistica.servicio_logistica.ruta.models.Ruta;
import com.logistica.servicio_logistica.models.Entrega;
import com.logistica.servicio_logistica.camion.models.Camion;
import com.logistica.servicio_logistica.models.Direccion;
import java.util.ArrayList;
import java.util.List;
import java.time.LocalDate;

import org.springframework.stereotype.Service;

@Service
public class GeneradorRuta {
    private GestorEntregas gestorEntregas;
    private GestorCamiones gestorCamiones;
    private GestorRuta gestorRuta;

    public GeneradorRuta(GestorEntregas gestorEntregas, GestorCamiones gestorCamiones, GestorRuta gestorRuta) {
        this.gestorEntregas = gestorEntregas;
        this.gestorCamiones = gestorCamiones;
        this.gestorRuta = gestorRuta;
    }

    public void generarRuta() {
        List<Camion> camiones = gestorCamiones.obtenerUnCamion();

        List<Entrega> entregas = gestorEntregas.obtenerEntregasPendientes();
        entregas = ordenarPorCercania(entregas);
        List<Ruta> rutasGeneradas = new ArrayList<>();
        
        for (Camion camion : camiones) {
            int volumenDisponible = camion.getVolumen();
            int pesoTotal = camion.getPesoMaximo();
            int alturaMaxima = camion.getAlturaMaxima();
            List<Entrega> entregasAsignadas = new ArrayList<>();

            for (Entrega entrega : entregas) {
                if (entrega.calcularVolumen() <= volumenDisponible && entrega.calcularPeso() <= pesoTotal && entrega.calcularAltura() <= alturaMaxima) {
                    entregasAsignadas.add(entrega);
                    volumenDisponible -= entrega.getVolumen();
                    pesoTotal -= entrega.getPeso();
                }

                else { break; } // Si no se puede asignar más entregas al camión, salir del bucle
            }

            Ruta ruta = new Ruta(camion, LocalDate.now(), entregasAsignadas);
            rutasGeneradas.add(ruta);
        }

        gestorRuta.agregarVariasRutas(rutasGeneradas);
    }

    private List<Direccion> obtenerListaDirecciones(List<Entrega> entregas) {
        List<Direccion> direcciones = new ArrayList<>();
        
        for (Entrega entrega : entregas) {
            direcciones.add(entrega.getDireccion());
        }

        return direcciones;
    }

    private List<Entrega> ordenarPorCercania(List<Entrega> entregas) {
        List<Direccion> direcciones = obtenerListaDirecciones(entregas);

        // Implementar lógica de ordenamiento por cercanía aquí
        // Se tiene que conectar a un servidor externo que ordene las direcciones y devuelva la lista ordenada

        return entregas;
    }
}
