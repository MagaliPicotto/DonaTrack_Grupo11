package com.donatrack.incentivos.perfil.dominio;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import com.donatrack.incentivos.misiones.dominio.CategoriaDonante;
import com.donatrack.incentivos.misiones.dominio.Insignia;
import com.donatrack.incentivos.misiones.dominio.Mision;
import com.donatrack.incentivos.misiones.dominio.MisionAsignada;

public class PerfilIncentivo {

    private UUID idPersona;
    private CategoriaDonante categoria;
    private MisionAsignada misionActual;
    private boolean insigniasVisibles;
    private List<MisionAsignada> misionesCompletadas;

    public PerfilIncentivo(
        UUID idPersona,
        CategoriaDonante categoria,
        Mision misionInicial,
        boolean insigniasVisibles,
        List<MisionAsignada> misionesCompletadas
    ) {
        this.idPersona = idPersona;
        this.categoria = categoria;
        this.misionActual = new MisionAsignada(misionInicial, 0, null);
        this.insigniasVisibles = insigniasVisibles;
        this.misionesCompletadas = misionesCompletadas;
    }

    public UUID getIdPersona() {
        return idPersona;
    }

    public void setIdPersona(UUID idPersona) {
        this.idPersona = idPersona;
    }

    public CategoriaDonante getCategoria() {
        return categoria;
    }

    public void setCategoria(CategoriaDonante categoria) {
        this.categoria = categoria;
    }

    public MisionAsignada getMisionActual() {
        return misionActual;
    }

    public void setMisionActual(MisionAsignada misionActual) {
        this.misionActual = misionActual;
    }

    public boolean isInsigniasVisibles() {
        return insigniasVisibles;
    }

    public void setInsigniasVisibles(boolean insigniasVisibles) {
        this.insigniasVisibles = insigniasVisibles;
    }

    public List<MisionAsignada> getMisionesCompletadas() {
        return misionesCompletadas;
    }

    public void setMisionesCompletadas(List<MisionAsignada> misionesCompletadas) {
        this.misionesCompletadas = misionesCompletadas;
    }

    public void completarMisionActual(LocalDate fechaCompletada) {
        misionActual.setFechaCompletada(fechaCompletada);
        misionesCompletadas.add(misionActual);
    }

    public void asignarNuevaMision(Mision mision) {
        this.misionActual = mision == null ? null : new MisionAsignada(mision, 0, null);
    }

    public void pasarCategoria(CategoriaDonante categoria) {
        this.categoria = categoria;
    }

    public void configurarVisibilidadInsignias(boolean visible) {
        this.insigniasVisibles = visible;
    }

    public List<Insignia> getInsigniasObtenidas() {
        return misionesCompletadas.stream()
            .map(MisionAsignada::obtenerInsignia)
            .collect(Collectors.toList());
    }

    public int obtenerCantidadMisionesCompletadasDelMes(int mes, int anio) {
        YearMonth periodo = YearMonth.of(anio, mes);
        return (int) misionesCompletadas.stream()
            .filter(misionCompletada -> YearMonth.from(misionCompletada.getFechaCompletada()).equals(periodo))
            .count();
    }
}

