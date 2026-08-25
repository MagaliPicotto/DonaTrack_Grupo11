package com.donatrack.incentivos.ranking.dominio;

import com.donatrack.incentivos.perfil.dominio.PerfilIncentivo;

public class PosicionRanking {

    private PerfilIncentivo perfilIncentivo;
    private int posicion;
    private int misionesCompletadas;

    public PosicionRanking(PerfilIncentivo perfilIncentivo, int posicion, int misionesCompletadas) {
        this.perfilIncentivo = perfilIncentivo;
        this.posicion = posicion;
        this.misionesCompletadas = misionesCompletadas;
    }

    public PerfilIncentivo getPerfilIncentivo() {
        return perfilIncentivo;
    }

    public void setPerfilIncentivo(PerfilIncentivo perfilIncentivo) {
        this.perfilIncentivo = perfilIncentivo;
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

