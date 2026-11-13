package com.donatrack.cliente.publico.formularios;

/** Dirección (DireccionDto). El número viaja como texto y lo valida ValidadorFormularios. */
public class DireccionForm {

    private String calle;
    private String numero;
    private String departamento;
    private String ciudad;
    private String provincia;
    private String codigoPostal;
    private String pais = "Argentina";

    public String getCalle() { return calle; }
    public void setCalle(String calle) { this.calle = calle; }
    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }
    public String getDepartamento() { return departamento; }
    public void setDepartamento(String departamento) { this.departamento = departamento; }
    public String getCiudad() { return ciudad; }
    public void setCiudad(String ciudad) { this.ciudad = ciudad; }
    public String getProvincia() { return provincia; }
    public void setProvincia(String provincia) { this.provincia = provincia; }
    public String getCodigoPostal() { return codigoPostal; }
    public void setCodigoPostal(String codigoPostal) { this.codigoPostal = codigoPostal; }
    public String getPais() { return pais; }
    public void setPais(String pais) { this.pais = pais; }

}
