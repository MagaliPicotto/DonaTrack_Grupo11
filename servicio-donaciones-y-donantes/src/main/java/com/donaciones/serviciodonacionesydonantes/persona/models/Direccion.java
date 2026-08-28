package com.donaciones.serviciodonacionesydonantes.persona.models;

import io.swagger.v3.oas.annotations.media.Schema;

public class Direccion {
    @Schema(example = "Av. Corrientes")
    private String calle;
    @Schema(example = "1234")
    private int numero;
    @Schema(example = "CABA")
    private String ciudad;
    @Schema(example = "Buenos Aires")
    private String provincia;
    @Schema(example = "Argentina")
    private String pais;
    @Schema(example = "3A")
    private String departamento;
    @Schema(example = "C1043")
    private String codigoPostal;

    public Direccion(String calle) {
        this(calle, 0, "Sin ciudad", "Sin provincia", "Sin pais", null, null);
    }

    public Direccion(String calle, int numero, String ciudad, String provincia, String pais, String departamento, String codigoPostal) {
        this.calle = calle;
        this.numero = numero;
        this.ciudad = ciudad;
        this.provincia = provincia;
        this.pais = pais;
        this.departamento = departamento;
        this.codigoPostal = codigoPostal;
    }

    public String getCalle() {
        return this.calle;
    }

    public void setCalle(String calle) {
        this.calle = calle;
    }

    public int getNumero() {
        return this.numero;
    }

    public void setNumero(int numero) {
        this.numero = numero;
    }

    public String getCiudad() {
        return this.ciudad;
    }

    public void setCiudad(String ciudad) {
        this.ciudad = ciudad;
    }

    public String getProvincia() {
        return this.provincia;
    }

    public void setProvincia(String provincia) {
        this.provincia = provincia;
    }

    public String getPais() {
        return this.pais;
    }

    public void setPais(String pais) {
        this.pais = pais;
    }

    public String getDepartamento() {
        return this.departamento;
    }

    public void setDepartamento(String departamento) {
        this.departamento = departamento;
    }

    public String getCodigoPostal() {
        return this.codigoPostal;
    }

    public void setCodigoPostal(String codigoPostal) {
        this.codigoPostal = codigoPostal;
    }
}