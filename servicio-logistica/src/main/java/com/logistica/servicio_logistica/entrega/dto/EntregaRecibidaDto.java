package com.logistica.servicio_logistica.entrega.dto;

public class EntregaRecibidaDto {
    private String foto;

    public EntregaRecibidaDto() {
    }

    public EntregaRecibidaDto(String foto) {
        this.foto = foto;
    }

    public String getFoto() {
        return foto;
    }

    public void setFoto(String foto) {
        this.foto = foto;
    }
}
