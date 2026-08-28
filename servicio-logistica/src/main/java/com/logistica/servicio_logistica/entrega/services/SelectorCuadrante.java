package com.logistica.servicio_logistica.entrega.services;

import org.springframework.stereotype.Service;

@Service
public class SelectorCuadrante {
    private final Double latitudReferencia;
    private final Double longitudReferencia;

    public SelectorCuadrante() {
        this.latitudReferencia = -34.639270110758616;
        this.longitudReferencia = -58.52918047749428;
    }

    public int seleccionarCuadrante(Double latitud, Double longitud) {
        if (latitud == null || longitud == null) {
            throw new IllegalArgumentException("Latitud y longitud no pueden ser nulas");
        }

        if (latitud >= latitudReferencia) {
            if (longitud >= longitudReferencia) {
                return 1;
            } 
            return 2;
        } 

        else {
            if (longitud >= longitudReferencia) {
                return 4;
            }     
            return 3;
        }
    }
}
