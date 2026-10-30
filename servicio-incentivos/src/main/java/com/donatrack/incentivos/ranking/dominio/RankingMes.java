package com.donatrack.incentivos.ranking.dominio;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** Ranking de un mes cerrado: lo genera el job del día 1 con el mes anterior. */
@Entity
@Table(
    name = "ranking_mision",
    uniqueConstraints = @UniqueConstraint(columnNames = {"mes", "anio"})
)
public class RankingMes {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_ranking")
    private Long id;

    @Column(name = "mes", nullable = false)
    private int mes;

    @Column(name = "anio", nullable = false)
    private int anio;

    @OneToMany(fetch = FetchType.EAGER, cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "id_ranking", nullable = false)
    @OrderBy("posicion")
    private List<PosicionRanking> posiciones = new ArrayList<>();

    /** Requerido por JPA. */
    protected RankingMes() {
    }

    public RankingMes(int mes, int anio, List<PosicionRanking> posiciones) {
        this.mes = mes;
        this.anio = anio;
        this.posiciones = new ArrayList<>(posiciones);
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

    public Integer obtenerNumeroRanking(UUID idPersona) {
        return posiciones.stream()
            .filter(posicionRanking -> posicionRanking.getPerfilIncentivo().getIdPersona().equals(idPersona))
            .map(PosicionRanking::getPosicion)
            .findFirst()
            .orElse(null);
    }

    public List<PosicionRanking> obtenerPosiciones(int cantidadPosiciones) {
        return posiciones.stream().limit(cantidadPosiciones).toList();
    }
}

