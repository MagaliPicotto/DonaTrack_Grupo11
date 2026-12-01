package com.donaciones.serviciodonacionesydonantes.donante.services;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Lo que pasó con cada fila de un archivo de donantes: agregados (nuevos), ya existentes (mismo email: se actualizan
 * sus datos), omitidos (el documento ya lo tiene otra persona) y con error (la fila no se pudo leer o el alta falló).
 * Una fila con error no corta la importación. Del detalle se guardan las primeras {@value #MAXIMO_DETALLE} filas.
 */
public class ResultadoImportacion {

    static final int MAXIMO_DETALLE = 50;

    private int filasLeidas;
    private final List<UUID> agregados = new ArrayList<>();
    private final List<UUID> existentes = new ArrayList<>();
    private int omitidos;
    private int conError;
    private final List<String> detalle = new ArrayList<>();

    void filaLeida() {
        filasLeidas++;
    }

    void agregado(UUID id) {
        agregados.add(id);
    }

    void existente(UUID id) {
        existentes.add(id);
    }

    void omitido(int fila, String motivo) {
        omitidos++;
        anotar(fila, motivo);
    }

    void error(int fila, String motivo) {
        conError++;
        anotar(fila, motivo);
    }

    private void anotar(int fila, String motivo) {
        if (detalle.size() < MAXIMO_DETALLE) {
            detalle.add("Fila " + fila + ": " + (motivo == null || motivo.isBlank() ? "no se pudo procesar" : motivo));
        }
    }

    /** Donantes nuevos y existentes: a los que no tengan usuario se les genera uno. */
    public List<UUID> procesados() {
        List<UUID> todos = new ArrayList<>(agregados);
        todos.addAll(existentes);
        return todos;
    }

    public int getFilasLeidas() { return filasLeidas; }
    public int getAgregados() { return agregados.size(); }
    public int getExistentes() { return existentes.size(); }
    public int getOmitidos() { return omitidos; }
    public int getConError() { return conError; }
    public List<String> getDetalle() { return List.copyOf(detalle); }
}
