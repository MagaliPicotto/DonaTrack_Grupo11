package com.donatrack.incentivos.perfil.dominio;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.stream.Collectors;

import com.donatrack.incentivos.misiones.dominio.CategoriaDonante;
import com.donatrack.incentivos.misiones.dominio.Insignia;
import com.donatrack.incentivos.misiones.dominio.Mision;
import com.donatrack.incentivos.misiones.dominio.MisionAsignada;

public class PerfilIncentivo {

    private Documento documento;
    private CategoriaDonante categoria;
    private Mision misionActual;
    private boolean insigniasVisibles;
    private List<MisionAsignada> misionesCompletadas;

    public PerfilIncentivo(
        Documento documento,
        CategoriaDonante categoria,
        Mision misionActual,
        boolean insigniasVisibles,
        List<MisionAsignada> misionesCompletadas
    ) {
        this.documento = documento;
        this.categoria = categoria;
        this.misionActual = misionActual;
        this.insigniasVisibles = insigniasVisibles;
        this.misionesCompletadas = misionesCompletadas;
    }

    public Documento getDocumento() {
        return documento;
    }

    public void setDocumento(Documento documento) {
        this.documento = documento;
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

    public List<MisionAsignada> getMisionesCompletadas() {
        return misionesCompletadas;
    }

    public void setMisionesCompletadas(List<MisionAsignada> misionesCompletadas) {
        this.misionesCompletadas = misionesCompletadas;
    }

    public void completarMisionActual(LocalDate fechaCompletada) {
        misionesCompletadas.add(new MisionAsignada(misionActual, misionActual.getInsignia(), fechaCompletada));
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
            .map(MisionAsignada::getInsignia)
            .collect(Collectors.toList());
    }

    public int obtenerCantidadMisionesCompletadasDelMes(int mes, int anio) {
        YearMonth periodo = YearMonth.of(anio, mes);
        return (int) misionesCompletadas.stream()
            .filter(misionCompletada -> YearMonth.from(misionCompletada.getFechaCompletada()).equals(periodo))
            .count();
    }
}

