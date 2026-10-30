package com.donatrack.incentivos.perfil.dominio;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import com.donatrack.incentivos.misiones.dominio.CategoriaDonante;
import com.donatrack.incentivos.misiones.dominio.Insignia;
import com.donatrack.incentivos.misiones.dominio.Mision;
import com.donatrack.incentivos.misiones.dominio.MisionAsignada;

@Entity
@Table(name = "perfil_incentivo")
public class PerfilIncentivo {

    // Mismo id que la persona en servicio-donaciones: no se genera acá.
    @Id
    @Column(name = "id_persona")
    private UUID idPersona;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_categoria_donante", nullable = false)
    private CategoriaDonante categoria;

    @Column(name = "insignias_visibles", nullable = false)
    private boolean insigniasVisibles;

    // Control de concurrencia optimista: si dos pedidos modifican el mismo perfil a la vez, el segundo
    // falla en lugar de pisar al primero. En null indica perfil nuevo (Spring Data hace persist, no merge).
    @Version
    @Column(name = "version")
    private Long version;

    // Baja lógica: el perfil no se borra para no alterar rankings cerrados ni publicaciones ya hechas.
    @Column(name = "fecha_baja")
    private LocalDateTime fechaBaja;

    // La misión actual es la que no tiene fecha de completada; el resto son las completadas.
    @OneToMany(fetch = FetchType.EAGER, cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "id_persona", nullable = false)
    @OrderBy("id")
    private List<MisionAsignada> misiones = new ArrayList<>();

    /** Requerido por JPA. */
    protected PerfilIncentivo() {
    }

    public PerfilIncentivo(
        UUID idPersona,
        CategoriaDonante categoria,
        Mision misionInicial,
        boolean insigniasVisibles
    ) {
        this.idPersona = idPersona;
        this.categoria = categoria;
        this.insigniasVisibles = insigniasVisibles;
        asignarNuevaMision(misionInicial);
    }

    public UUID getIdPersona() {
        return idPersona;
    }

    public CategoriaDonante getCategoria() {
        return categoria;
    }

    public void setCategoria(CategoriaDonante categoria) {
        this.categoria = categoria;
    }

    /** La misión en curso, o {@code null} si ya completó todas. */
    public MisionAsignada getMisionActual() {
        return misiones.stream()
            .filter(mision -> mision.getFechaCompletada() == null)
            .findFirst()
            .orElse(null);
    }

    public boolean isInsigniasVisibles() {
        return insigniasVisibles;
    }

    public void setInsigniasVisibles(boolean insigniasVisibles) {
        this.insigniasVisibles = insigniasVisibles;
    }

    public List<MisionAsignada> getMisionesCompletadas() {
        return misiones.stream()
            .filter(mision -> mision.getFechaCompletada() != null)
            .toList();
    }

    public void completarMisionActual(LocalDate fechaCompletada) {
        getMisionActual().setFechaCompletada(fechaCompletada);
    }

    public void asignarNuevaMision(Mision mision) {
        if (mision != null) {
            misiones.add(new MisionAsignada(mision, 0, null));
        }
    }

    public void darDeBaja(LocalDateTime fecha) {
        this.fechaBaja = fecha;
    }

    public boolean estaActivo() {
        return fechaBaja == null;
    }

    public LocalDateTime getFechaBaja() {
        return fechaBaja;
    }

    public void pasarCategoria(CategoriaDonante categoria) {
        this.categoria = categoria;
    }

    public void configurarVisibilidadInsignias(boolean visible) {
        this.insigniasVisibles = visible;
    }

    public List<Insignia> getInsigniasObtenidas() {
        return getMisionesCompletadas().stream()
            .map(MisionAsignada::obtenerInsignia)
            .collect(Collectors.toList());
    }

    public int obtenerCantidadMisionesCompletadasDelMes(int mes, int anio) {
        YearMonth periodo = YearMonth.of(anio, mes);
        return (int) getMisionesCompletadas().stream()
            .filter(misionCompletada -> YearMonth.from(misionCompletada.getFechaCompletada()).equals(periodo))
            .count();
    }
}
