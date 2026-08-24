package com.donatrack.incentivos.ranking.dominio;

import java.util.List;

public class RankingMes {

    private int mes;
    private int anio;
    private List<PosicionRanking> posiciones;

    public RankingMes(int mes, int anio, List<PosicionRanking> posiciones) {
        this.mes = mes;
        this.anio = anio;
        this.posiciones = posiciones;
    }

    public int getMes() {
        return mes;
    }

    public void setMes(int mes) {
        this.mes = mes;
    }

    public int getAnio() {
        return anio;
    }

    public void setAnio(int anio) {
        this.anio = anio;
    }

    public List<PosicionRanking> getPosiciones() {
        return posiciones;
    }

    public void setPosiciones(List<PosicionRanking> posiciones) {
        this.posiciones = posiciones;
    }

    public Integer obtenerNumeroRanking(Long idDonante) {
        return posiciones.stream()
            .filter(posicionRanking -> posicionRanking.getPerfilIncentivoDonante().getIdDonante().equals(idDonante))
            .map(PosicionRanking::getPosicion)
            .findFirst()
            .orElse(null);
    }

    public List<PosicionRanking> obtenerPosiciones(int cantidadPosiciones) {
        return posiciones.stream().limit(cantidadPosiciones).toList();
    }
}
