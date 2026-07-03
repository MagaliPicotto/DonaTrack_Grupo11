package com.donatrack.incentivos.ranking.dominio;

import com.donatrack.incentivos.perfil.dominio.PerfilIncentivoDonante;

public class PosicionRanking {

    private PerfilIncentivoDonante perfilIncentivoDonante;
    private int posicion;
    private int misionesCompletadas;

    public PosicionRanking(PerfilIncentivoDonante perfilIncentivoDonante, int posicion, int misionesCompletadas) {
        this.perfilIncentivoDonante = perfilIncentivoDonante;
        this.posicion = posicion;
        this.misionesCompletadas = misionesCompletadas;
    }

    public PerfilIncentivoDonante getPerfilIncentivoDonante() {
        return perfilIncentivoDonante;
    }

    public void setPerfilIncentivoDonante(PerfilIncentivoDonante perfilIncentivoDonante) {
        this.perfilIncentivoDonante = perfilIncentivoDonante;
    }

    public int getPosicion() {
        return posicion;
    }

    public void setPosicion(int posicion) {
        this.posicion = posicion;
    }

    public int getMisionesCompletadas() {
        return misionesCompletadas;
    }

    public void setMisionesCompletadas(int misionesCompletadas) {
        this.misionesCompletadas = misionesCompletadas;
    }
}
