package com.donatrack.incentivos.misiones.dominio;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

@Entity
@Table(name = "categoria_donante")
public class CategoriaDonante {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_categoria_donante")
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "nombre", nullable = false, unique = true, length = 50)
    private Categoria nombre;

    // El orden de la lista es el orden en que se asignan las misiones (columna mision.orden).
    @OneToMany(fetch = FetchType.EAGER, cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "id_categoria_donante")
    @OrderColumn(name = "orden")
    private List<Mision> misiones = new ArrayList<>();

    /** Requerido por JPA. */
    protected CategoriaDonante() {
    }

    public CategoriaDonante(Categoria nombre, List<Mision> misiones) {
        this.nombre = nombre;
        this.misiones = new ArrayList<>(misiones);
    }

    public Long getId() {
        return id;
    }

    public Categoria getNombre() {
        return nombre;
    }

    public void setNombre(Categoria nombre) {
        this.nombre = nombre;
    }

    public List<Mision> getMisiones() {
        return Collections.unmodifiableList(misiones);
    }

    public void setMisiones(List<Mision> misiones) {
        this.misiones.clear();
        this.misiones.addAll(misiones);
    }

    public boolean categoriaCompleta(List<MisionAsignada> misionesCompletadas) {
        return misiones.stream().allMatch(mision ->
            misionesCompletadas.stream().anyMatch(completada -> completada.getMision().equals(mision))
        );
    }

    public Mision primeraMision() {
        return misiones.isEmpty() ? null : misiones.get(0);
    }

    public Mision siguienteMision(Mision misionActual) {
        for (int i = 0; i < misiones.size(); i++) {
            if (misiones.get(i).equals(misionActual) && i + 1 < misiones.size()) {
                return misiones.get(i + 1);
            }
        }

        return null;
    }
}

