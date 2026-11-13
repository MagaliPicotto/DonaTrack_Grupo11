package com.donatrack.cliente.publico.formularios;

/** Registro de donante persona humana (POST /donantes con tipoPersona=HUMANA). */
public class RegistroHumanoForm extends RegistroBaseForm {

    private String nombre;
    private String apellido;
    private String fechaNacimiento;
    private String genero;
    private String tipoDocumento = "DNI";
    private String numeroDocumento;

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getApellido() { return apellido; }
    public void setApellido(String apellido) { this.apellido = apellido; }
    public String getFechaNacimiento() { return fechaNacimiento; }
    public void setFechaNacimiento(String fechaNacimiento) { this.fechaNacimiento = fechaNacimiento; }
    public String getGenero() { return genero; }
    public void setGenero(String genero) { this.genero = genero; }
    public String getTipoDocumento() { return tipoDocumento; }
    public void setTipoDocumento(String tipoDocumento) { this.tipoDocumento = tipoDocumento; }
    public String getNumeroDocumento() { return numeroDocumento; }
    public void setNumeroDocumento(String numeroDocumento) { this.numeroDocumento = numeroDocumento; }

}
