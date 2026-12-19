package com.donatrack.cliente.web.admin;

import java.util.ArrayList;
import java.util.List;

/**
 * Datos del formulario de alta y edición de donante (R3 y R15). Persona humana o jurídica;
 * la jurídica incluye rubro y representantes.
 */
public class DonanteForm {

    public static final String HUMANA = "humana";
    public static final String JURIDICA = "juridica";

    private String tipo = HUMANA;
    private String nombre;
    private String apellido;
    private String fechaNacimiento;
    private String genero;
    private String tipoDocumento = "DNI";
    private String numeroDocumento;
    private String razonSocial;
    private String cuit;
    private String tipoJuridico;
    private String rubro;
    private String calle;
    private String altura;
    private String ciudad;
    private String provincia;
    private String correo;
    private String telefono;
    private String whatsapp;
    private String contactoPredeterminado = "MAIL";
    private List<RepresentanteForm> representantes = new ArrayList<>(List.of(new RepresentanteForm()));

    public boolean esJuridica() {
        return JURIDICA.equals(tipo);
    }

    public static class RepresentanteForm {
        private String nombre;
        private String apellido;
        private String tipoDocumento = "DNI";
        private String documento;
        private String correo;
        private String fechaNacimiento;
        private String genero;

        public String getNombre() { return nombre; }
        public void setNombre(String nombre) { this.nombre = nombre; }
        public String getApellido() { return apellido; }
        public void setApellido(String apellido) { this.apellido = apellido; }
        public String getTipoDocumento() { return tipoDocumento; }
        public void setTipoDocumento(String tipoDocumento) { this.tipoDocumento = tipoDocumento; }
        public String getDocumento() { return documento; }
        public void setDocumento(String documento) { this.documento = documento; }
        public String getCorreo() { return correo; }
        public void setCorreo(String correo) { this.correo = correo; }
        public String getFechaNacimiento() { return fechaNacimiento; }
        public void setFechaNacimiento(String fechaNacimiento) { this.fechaNacimiento = fechaNacimiento; }
        public String getGenero() { return genero; }
        public void setGenero(String genero) { this.genero = genero; }
    }

    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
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
    public String getRazonSocial() { return razonSocial; }
    public void setRazonSocial(String razonSocial) { this.razonSocial = razonSocial; }
    public String getCuit() { return cuit; }
    public void setCuit(String cuit) { this.cuit = cuit; }
    public String getTipoJuridico() { return tipoJuridico; }
    public void setTipoJuridico(String tipoJuridico) { this.tipoJuridico = tipoJuridico; }
    public String getRubro() { return rubro; }
    public void setRubro(String rubro) { this.rubro = rubro; }
    public String getCalle() { return calle; }
    public void setCalle(String calle) { this.calle = calle; }
    public String getAltura() { return altura; }
    public void setAltura(String altura) { this.altura = altura; }
    public String getCiudad() { return ciudad; }
    public void setCiudad(String ciudad) { this.ciudad = ciudad; }
    public String getProvincia() { return provincia; }
    public void setProvincia(String provincia) { this.provincia = provincia; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getWhatsapp() { return whatsapp; }
    public void setWhatsapp(String whatsapp) { this.whatsapp = whatsapp; }
    public String getContactoPredeterminado() { return contactoPredeterminado; }
    public void setContactoPredeterminado(String contactoPredeterminado) { this.contactoPredeterminado = contactoPredeterminado; }
    public List<RepresentanteForm> getRepresentantes() { return representantes; }
    public void setRepresentantes(List<RepresentanteForm> representantes) { this.representantes = representantes; }

}
