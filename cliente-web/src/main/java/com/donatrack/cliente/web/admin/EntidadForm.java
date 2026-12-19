package com.donatrack.cliente.web.admin;

import java.util.ArrayList;
import java.util.List;

import com.donatrack.cliente.web.admin.DonanteForm.RepresentanteForm;

/**
 * Datos del formulario de alta y edición de entidad beneficiaria (boceto 49, R3): persona jurídica con
 * razón social, CUIT, tipo jurídico y rubro, dirección, teléfono, correos y representantes designados.
 * Corresponde a EntidadBeneficiariaDto del servicio de donaciones.
 */
public class EntidadForm {

    private String razonSocial;
    private String cuit;
    private String tipoJuridico;
    private String rubro;
    private String calle;
    private String localidad;
    private String provincia;
    private String telefono;
    private String correo;
    private String correoAlternativo;
    private List<RepresentanteForm> representantes = new ArrayList<>(List.of(new RepresentanteForm()));

    /** Precarga para la edición, a partir de los datos de muestra. */
    static EntidadForm desde(AdminDatos.Entidad e) {
        EntidadForm f = new EntidadForm();
        f.razonSocial = e.razonSocial();
        f.cuit = e.cuit();
        f.tipoJuridico = e.tipoJuridico();
        f.rubro = e.rubro();
        f.calle = e.calle();
        f.localidad = e.localidad();
        f.provincia = e.provincia();
        f.telefono = e.telefono();
        f.correo = e.correo();
        f.correoAlternativo = e.correoAlternativo();
        f.representantes = new ArrayList<>(e.representantes().stream().map(r -> {
            RepresentanteForm rf = new RepresentanteForm();
            rf.setNombre(r.nombre());
            rf.setApellido(r.apellido());
            rf.setDocumento(r.documento());
            rf.setCorreo(r.correo());
            return rf;
        }).toList());
        return f;
    }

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
    public String getLocalidad() { return localidad; }
    public void setLocalidad(String localidad) { this.localidad = localidad; }
    public String getProvincia() { return provincia; }
    public void setProvincia(String provincia) { this.provincia = provincia; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getCorreoAlternativo() { return correoAlternativo; }
    public void setCorreoAlternativo(String correoAlternativo) { this.correoAlternativo = correoAlternativo; }
    public List<RepresentanteForm> getRepresentantes() { return representantes; }
    public void setRepresentantes(List<RepresentanteForm> representantes) { this.representantes = representantes; }

}
