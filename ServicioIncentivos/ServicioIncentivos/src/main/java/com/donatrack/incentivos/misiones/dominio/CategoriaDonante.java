package com.donatrack.incentivos.misiones.dominio;

import java.util.List;

public class CategoriaDonante {

    private int id;
    private Categoria nombre;
    private List<Mision> misiones;

    public CategoriaDonante(int id, Categoria nombre, List<Mision> misiones) {
        this.id = id;
        this.nombre = nombre;
        this.misiones = List.copyOf(misiones);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Categoria getNombre() {
        return nombre;
    }

    public void setNombre(Categoria nombre) {
        this.nombre = nombre;
    }

    public List<Mision> getMisiones() {
        return misiones;
    }

    public void setMisiones(List<Mision> misiones) {
        this.misiones = List.copyOf(misiones);
    }

    public boolean categoriaCompleta(List<MisionCompletada> misionesCompletadas) {
        return misiones.stream().allMatch(mision ->
            misionesCompletadas.stream().anyMatch(completada -> completada.getMision().equals(mision))
        );
    }

    public Mision siguienteMision(Mision misionActual) {
        if (misionActual == null) {
            return misiones.isEmpty() ? null : misiones.get(0);
        }

        for (int i = 0; i < misiones.size(); i++) {
            if (misiones.get(i).equals(misionActual) && i + 1 < misiones.size()) {
                return misiones.get(i + 1);
            }
        }

        return null;
    }
}
