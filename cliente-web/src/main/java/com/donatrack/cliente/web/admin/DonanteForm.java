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

    /** Precarga para la edición, a partir de los datos de muestra. */
    static DonanteForm desde(AdminDatos.Donante d) {
        DonanteForm f = new DonanteForm();
        f.tipo = d.juridica() ? JURIDICA : HUMANA;
        String[] documento = d.documento().split(" ", 2);
        if (d.juridica()) {
            f.razonSocial = d.nombre();
            f.cuit = documento[1];
            f.tipoJuridico = switch (d.tipo()) {
                case "ONG" -> "ONG";
                case "Institución" -> "INSTITUCION";
                case "Gubernamental" -> "GUBERNAMENTAL";
                default -> "EMPRESA";
            };
            f.rubro = "Donaciones generales";
            f.representantes = new ArrayList<>(d.representantes().stream().map(r -> {
                RepresentanteForm rf = new RepresentanteForm();
                rf.setNombre(r.nombre());
                rf.setDocumento(r.documento());
                rf.setCargo(r.cargo());
                rf.setCorreo(r.correo());
                return rf;
            }).toList());
        } else {
            String[] partes = d.nombre().split(" ", 2);
            f.nombre = partes[0];
            f.apellido = partes.length > 1 ? partes[1] : "";
            f.tipoDocumento = documento[0];
            f.numeroDocumento = documento[1];
        }
        String[] direccion = d.direccion().split(",", 2);
        int espacio = direccion[0].lastIndexOf(' ');
        f.calle = direccion[0].substring(0, espacio);
        f.altura = direccion[0].substring(espacio + 1);
        f.ciudad = direccion.length > 1 ? direccion[1].trim() : "";
        f.provincia = "CABA".equals(f.ciudad) ? "Ciudad Autónoma de Buenos Aires" : "Buenos Aires";
        f.correo = d.correo();
        f.telefono = d.telefono();
        f.contactoPredeterminado = d.contactoPredeterminado().toUpperCase();
        return f;
    }

    public static class RepresentanteForm {
        private String nombre;
        private String documento;
        private String cargo;
        private String correo;

        public String getNombre() { return nombre; }
        public void setNombre(String nombre) { this.nombre = nombre; }
        public String getDocumento() { return documento; }
        public void setDocumento(String documento) { this.documento = documento; }
        public String getCargo() { return cargo; }
        public void setCargo(String cargo) { this.cargo = cargo; }
        public String getCorreo() { return correo; }
        public void setCorreo(String correo) { this.correo = correo; }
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
