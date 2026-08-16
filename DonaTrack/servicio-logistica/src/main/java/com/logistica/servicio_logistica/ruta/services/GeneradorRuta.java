package com.logistica.servicio_logistica.ruta.services;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.logistica.servicio_logistica.camion.models.Camion;
import com.logistica.servicio_logistica.camion.services.GestorCamiones;
import com.logistica.servicio_logistica.donacionAsignada.models.Direccion;
import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.entrega.services.GestorEntregas;
import com.logistica.servicio_logistica.ruta.models.Ruta;

@Service
public class GeneradorRuta {
    private final GestorEntregas gestorEntregas;
    private final GestorCamiones gestorCamiones;
    private final GestorRuta gestorRuta;

    public GeneradorRuta(GestorEntregas gestorEntregas, GestorCamiones gestorCamiones, GestorRuta gestorRuta) {
        this.gestorEntregas = gestorEntregas;
        this.gestorCamiones = gestorCamiones;
        this.gestorRuta = gestorRuta;
    }

    public void generarRuta() {
        List<Camion> camiones = gestorCamiones.buscarCamionesDisponibles();

        List<Entrega> entregas = gestorEntregas.buscarEntregasPendientes();
        entregas = ordenarPorCercania(entregas);
        List<Ruta> rutasGeneradas = new ArrayList<>();
        
        for (Camion camion : camiones) {
            int volumenDisponible = camion.getVolumen();
            int pesoTotal = camion.getCarga();
            int alturaMaxima = camion.getAltura();
            List<Entrega> entregasAsignadas = new ArrayList<>();

            for (Entrega entrega : entregas) {
                if (entrega.calcularVolumen() <= volumenDisponible && entrega.calcularPeso() <= pesoTotal && entrega.calcularAltura() <= alturaMaxima) {
                    entregasAsignadas.add(entrega);
                    volumenDisponible -= entrega.calcularVolumen();
                    pesoTotal -= entrega.calcularPeso();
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
            direcciones.add(entrega.getCarga().get(0).getDireccionAsignada());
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
