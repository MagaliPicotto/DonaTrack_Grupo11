package com.logistica.servicio_logistica.donacionAsignada.models;

import org.springframework.data.mongodb.core.mapping.Field;

public class Direccion {

    @Field("calle")
    private String calle;

    @Field("numero")
    private int numero;

    @Field("ciudad")
    private String ciudad;

    @Field("provincia")
    private String provincia;

    @Field("pais")
    private String pais;

    @Field("departamento")
    private String departamento;

    @Field("codigo_postal")
    private String codigoPostal;

    @Field("latitud")
    private Double latitud;

    @Field("longitud")
    private Double longitud;

    public Direccion() {
    }

    public Direccion(String calle, int numero, String ciudad, String provincia,
                     String pais, String departamento, String codigoPostal) {
        this.calle = calle;
        this.numero = numero;
        this.ciudad = ciudad;
        this.provincia = provincia;
        this.pais = pais;
        this.departamento = departamento;
        this.codigoPostal = codigoPostal;
        this.latitud = null;
        this.longitud = null;
    }

    public String getCalle() { return calle; }
    public void setCalle(String calle) { this.calle = calle; }

    public int getNumero() { return numero; }
    public void setNumero(int numero) { this.numero = numero; }

    public String getCiudad() { return ciudad; }
    public void setCiudad(String ciudad) { this.ciudad = ciudad; }

    public String getProvincia() { return provincia; }
    public void setProvincia(String provincia) { this.provincia = provincia; }

    public String getPais() { return pais; }
    public void setPais(String pais) { this.pais = pais; }

    public String getDepartamento() { return departamento; }
    public void setDepartamento(String departamento) { this.departamento = departamento; }

    public String getCodigoPostal() { return codigoPostal; }
    public void setCodigoPostal(String codigoPostal) { this.codigoPostal = codigoPostal; }

    public Double getLatitud() { return latitud; }
    public void setLatitud(Double latitud) { this.latitud = latitud; }

    public Double getLongitud() { return longitud; }
    public void setLongitud(Double longitud) { this.longitud = longitud; }

    public String formatearDireccion() {
        return "%s %d, %s, %s, %s, %s, %s".formatted(
                calle, numero, ciudad, departamento, provincia, codigoPostal, pais);
    }
}