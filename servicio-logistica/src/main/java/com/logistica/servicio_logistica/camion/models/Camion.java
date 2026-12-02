package com.logistica.servicio_logistica.camion.models;

import java.util.ArrayList;
import java.util.List;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.annotation.Id;
import com.fasterxml.jackson.annotation.JsonProperty;

@Document(collection = "camiones")
public class Camion {

    @Id
    private String patente;

    @Field("volumen")
    private float volumen;

    @Field("altura")
    private float altura;

    @Field("peso_maxima")
    private float peso;

    @Field("disponible")
    private boolean disponible;

    /** Ids de usuario (autenticación) de los choferes que pueden manejar este camión. */
    @Field("ids_choferes")
    private List<String> idsChoferes = new ArrayList<>();

    public Camion() {
    }

    public Camion(String patente, float volumen, float altura, float peso, boolean disponible) {
        this.patente = patente;
        this.volumen = volumen;
        this.altura = altura;
        this.peso = peso;
        this.disponible = disponible;
    }

    public String getPatente() { return patente; }
    public void setPatente(String patente) { this.patente = patente; }

    public float getVolumen() { return volumen; }
    public void setVolumen(float volumen) { this.volumen = volumen; }

    public float getAltura() { return altura; }
    public void setAltura(float altura) { this.altura = altura; }

    public float getPeso() { return peso; }
    public void setPeso(float peso) { this.peso = peso; }

    // Jackson solo reconoce getters get…/is…: sin esto "disponible" no viajaba en las respuestas (GET /camiones).
    @JsonProperty("disponible")
    public boolean estaDisponible() { return disponible; }
    public void setDisponible(boolean disponible) { this.disponible = disponible; }

    public List<String> getIdsChoferes() { return idsChoferes == null ? List.of() : idsChoferes; }
    /** Jackson lo llama solo si el pedido trae "idsChoferes": así una modificación sin el campo no borra la lista. */
    public void setIdsChoferes(List<String> idsChoferes) {
        this.idsChoferes = idsChoferes == null ? new ArrayList<>() : new ArrayList<>(idsChoferes);
        this.choferesInformados = true;
    }

    @org.springframework.data.annotation.Transient
    @com.fasterxml.jackson.annotation.JsonIgnore
    private boolean choferesInformados;

    @com.fasterxml.jackson.annotation.JsonIgnore
    public boolean choferesInformados() { return choferesInformados; }

    /** Si ese chofer está habilitado para manejar el camión. */
    public boolean habilita(String idChofer) {
        return idChofer != null && getIdsChoferes().contains(idChofer);
    }
}