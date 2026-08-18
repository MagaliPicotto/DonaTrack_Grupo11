package com.donatrack.incentivos.perfil.dominio;

import java.util.Objects;

public class Documento {
    private TipoDocumento tipo;
    private String detalle;

    public Documento(TipoDocumento tipo, String detalle) {
        this.tipo = tipo;
        this.detalle = detalle;
    }

    public TipoDocumento getTipo() {
        return tipo;
    }

    public void setTipo(TipoDocumento tipo) {
        this.tipo = tipo;
    }

    public String getDetalle() {
        return detalle;
    }

    public void setDetalle(String detalle) {
        this.detalle = detalle;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Documento documento)) {
            return false;
        }
        return tipo == documento.tipo && Objects.equals(detalle, documento.detalle);
    }

    @Override
    public int hashCode() {
        return Objects.hash(tipo, detalle);
    }
}
