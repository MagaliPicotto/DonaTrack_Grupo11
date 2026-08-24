package com.logistica.servicio_logistica.entrega.dto;

public class EntregaRecibidaDto {
    private final String foto;

    public EntregaRecibidaDto(String foto) {
        this.foto = foto;
    }

    public String getFoto() {
        return foto;
    }
}
