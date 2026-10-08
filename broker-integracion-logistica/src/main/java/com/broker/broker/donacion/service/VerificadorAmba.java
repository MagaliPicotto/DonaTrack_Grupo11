package com.broker.broker.donacion.service;

import java.text.Normalizer;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.broker.broker.donacion.dto.Direccion;

@Service
public class VerificadorAmba {
    private static final Set<String> ALIAS_CABA = Set.of(
            "caba",
            "capital federal",
            "ciudad autonoma de buenos aires",
            "ciudad de buenos aires");

    private static final Set<String> PARTIDOS_AMBA = Set.of(
            "almirante brown",
            "avellaneda",
            "berazategui",
            "berisso",
            "brandsen",
            "campana",
            "canuelas",
            "ensenada",
            "escobar",
            "esteban echeverria",
            "exaltacion de la cruz",
            "ezeiza",
            "florencio varela",
            "general las heras",
            "general rodriguez",
            "general san martin",
            "hurlingham",
            "ituzaingo",
            "jose c paz",
            "la matanza",
            "lanus",
            "la plata",
            "lomas de zamora",
            "lujan",
            "marcos paz",
            "malvinas argentinas",
            "moreno",
            "merlo",
            "moron",
            "pilar",
            "presidente peron",
            "quilmes",
            "san fernando",
            "san isidro",
            "san miguel",
            "san vicente",
            "tigre",
            "tres de febrero",
            "vicente lopez",
            "zarate");

    public boolean esAmba(Direccion direccion) {
        if (direccion == null) {
            return false;
        }

        String ciudad = normalizar(direccion.getCiudad());
        String provincia = normalizar(direccion.getProvincia());
        return esCaba(ciudad) || esCaba(provincia) || PARTIDOS_AMBA.contains(ciudad);
    }

    private boolean esCaba(String valor) {
        return ALIAS_CABA.contains(valor);
    }

    private String normalizar(String valor) {
        if (valor == null) {
            return "";
        }

        String sinAcentos = Normalizer.normalize(valor, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sinAcentos.toLowerCase()
                .replace(".", "")
                .replaceAll("\\s+", " ")
                .trim();
    }
}
