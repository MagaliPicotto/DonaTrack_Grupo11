package com.donatrack.incentivos.ranking.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import com.donatrack.incentivos.perfil.dominio.PerfilIncentivo;

@Entity
@Table(
    name = "posicion",
    uniqueConstraints = @UniqueConstraint(columnNames = {"id_ranking", "id_persona"})
)
public class PosicionRanking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_posicion")
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_persona", nullable = false)
    private PerfilIncentivo perfilIncentivo;

    @Column(name = "posicion", nullable = false)
    private int posicion;

    @Column(name = "cantidad_misiones_completas", nullable = false)
    private int misionesCompletadas;

    /** Requerido por JPA. */
    protected PosicionRanking() {
    }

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

