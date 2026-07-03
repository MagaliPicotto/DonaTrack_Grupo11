package com.logistica.servicio_logistica.models;

/**
 * Dirección propia de servicio-logistica. Se define localmente (en vez de
 * reutilizar la clase del servicio de donaciones) porque este servicio no
 * tiene acceso a los archivos de los otros servicios.
 */
public class Direccion {

    private String calle;
    private int numero;
    private String ciudad;
    private String provincia;
    private String pais;
    private String departamento;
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
