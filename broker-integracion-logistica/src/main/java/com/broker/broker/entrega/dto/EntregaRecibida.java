package com.broker.broker.entrega.dto;

public class EntregaRecibida {
    private String foto;

    public EntregaRecibida() {
    }

    public EntregaRecibida(String foto) {
        this.foto = foto;
    }

    public String getFoto() {
        return foto;
    }

    public void setFoto(String foto) {
        this.foto = foto;
    }
}
