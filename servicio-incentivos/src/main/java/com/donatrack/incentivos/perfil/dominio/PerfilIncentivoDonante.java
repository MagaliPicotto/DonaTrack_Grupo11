package com.donatrack.incentivos.perfil.dominio;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.stream.Collectors;

import com.donatrack.incentivos.misiones.dominio.CategoriaDonante;
import com.donatrack.incentivos.misiones.dominio.Insignia;
import com.donatrack.incentivos.misiones.dominio.Mision;
import com.donatrack.incentivos.misiones.dominio.MisionCompletada;

public class PerfilIncentivoDonante {

    private Long idDonante;
    private CategoriaDonante categoria;
    private Mision misionActual;
    private boolean insigniasVisibles;
    private List<MisionCompletada> misionesCompletadas;

    public PerfilIncentivoDonante(
        Long idDonante,
        CategoriaDonante categoria,
        Mision misionActual,
        boolean insigniasVisibles,
        List<MisionCompletada> misionesCompletadas
    ) {
        this.idDonante = idDonante;
        this.categoria = categoria;
        this.misionActual = misionActual;
        this.insigniasVisibles = insigniasVisibles;
        this.misionesCompletadas = misionesCompletadas;
    }

    public Long getIdDonante() {
        return idDonante;
    }

    public void setIdDonante(Long idDonante) {
        this.idDonante = idDonante;
    }

    public CategoriaDonante getCategoria() {
        return categoria;
    }

    public void setCategoria(CategoriaDonante categoria) {
        this.categoria = categoria;
    }

    public Mision getMisionActual() {
        return misionActual;
    }

    public void setMisionActual(Mision misionActual) {
        this.misionActual = misionActual;
    }

    public boolean isInsigniasVisibles() {
        return insigniasVisibles;
    }

    public void setInsigniasVisibles(boolean insigniasVisibles) {
        this.insigniasVisibles = insigniasVisibles;
    }

    public List<MisionCompletada> getMisionesCompletadas() {
        return misionesCompletadas;
    }

    public void setMisionesCompletadas(List<MisionCompletada> misionesCompletadas) {
        this.misionesCompletadas = misionesCompletadas;
    }

    public void completarMisionActual(LocalDate fechaCompletada) {
        misionesCompletadas.add(new MisionCompletada(misionActual, misionActual.getInsignia(), fechaCompletada));
    }

    public void asignarNuevaMision(Mision mision) {
        this.misionActual = mision;
    }

    public void pasarCategoria(CategoriaDonante categoria) {
        this.categoria = categoria;
    }

    public void configurarVisibilidadInsignias(boolean visible) {
        this.insigniasVisibles = visible;
    }

    public List<Insignia> getInsigniasObtenidas() {
        return misionesCompletadas.stream()
            .map(MisionCompletada::getInsignia)
            .collect(Collectors.toList());
    }

    public int obtenerCantidadMisionesCompletadasDelMes(int mes, int anio) {
        YearMonth periodo = YearMonth.of(anio, mes);
        return (int) misionesCompletadas.stream()
            .filter(misionCompletada -> YearMonth.from(misionCompletada.getFechaCompletada()).equals(periodo))
            .count();
    }
}
