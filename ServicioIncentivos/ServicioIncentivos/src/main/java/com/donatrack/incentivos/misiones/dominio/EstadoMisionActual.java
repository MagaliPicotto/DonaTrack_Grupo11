package com.donatrack.incentivos.misiones.dominio;

public class EstadoMisionActual {

    private Mision mision;
    private int progresoActual;
    private int objetivo;
    private boolean completada;

    public EstadoMisionActual() {
    }

    public EstadoMisionActual(Mision mision, int progresoActual, int objetivo, boolean completada) {
        this.mision = mision;
        this.progresoActual = progresoActual;
        this.objetivo = objetivo;
        this.completada = completada;
    }

    public Mision getMision() {
        return mision;
    }

    public void setMision(Mision mision) {
        this.mision = mision;
    }

    public int getProgresoActual() {
        return progresoActual;
    }

    public void setProgresoActual(int progresoActual) {
        this.progresoActual = progresoActual;
    }

    public int getObjetivo() {
        return objetivo;
    }

    public void setObjetivo(int objetivo) {
        this.objetivo = objetivo;
    }

    public boolean isCompletada() {
        return completada;
    }

    public void setCompletada(boolean completada) {
        this.completada = completada;
    }
}
