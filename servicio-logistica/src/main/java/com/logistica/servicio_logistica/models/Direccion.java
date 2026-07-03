package com.logistica.servicio_logistica.models;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Dirección propia de servicio-logistica. Se define localmente (en vez de
 * reutilizar la clase del servicio de donaciones) porque este servicio no
 * tiene acceso a los archivos de los otros servicios.
 */
@Schema(description = "Dirección de entrega o de asignación de una donación")
public class Direccion {

    @Schema(description = "Calle", example = "Av. Siempre Viva")
    private String calle;

    @Schema(description = "Número de la calle", example = "742")
    private int numero;

    @Schema(description = "Ciudad", example = "Springfield")
    private String ciudad;

    @Schema(description = "Provincia", example = "Buenos Aires")
    private String provincia;

    @Schema(description = "País", example = "Argentina")
    private String pais;

    @Schema(description = "Departamento o piso/depto, opcional", example = "1A")
    private String departamento;

    @Schema(description = "Código postal", example = "1900")
    private String codigoPostal;

    public Direccion() {
    }

    public Direccion(String calle, int numero, String ciudad, String provincia, String pais,
                      String departamento, String codigoPostal) {
        this.calle = calle;
        this.numero = numero;
        this.ciudad = ciudad;
        this.provincia = provincia;
        this.pais = pais;
        this.departamento = departamento;
        this.codigoPostal = codigoPostal;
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
}
