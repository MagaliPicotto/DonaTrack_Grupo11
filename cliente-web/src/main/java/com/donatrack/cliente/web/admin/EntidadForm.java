package com.donatrack.cliente.web.admin;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.donatrack.cliente.web.admin.DonanteForm.RepresentanteForm;

/**
 * Datos del formulario de alta y edición de entidad beneficiaria (boceto 49, R3): persona jurídica con
 * razón social, CUIT, tipo jurídico y rubro, dirección, teléfono, correos y representantes designados.
 * Corresponde a EntidadBeneficiariaDto del servicio de donaciones. Lo usan el alta del admin y el registro público.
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
            return rf;
        }).toList());
        return f;
    }

    /** Campos obligatorios y formato de CUIT y correo (campo → mensaje); vacío si se puede guardar. */
    public Map<String, String> errores() {
        Map<String, String> errores = new LinkedHashMap<>();
        DonanteForm.requerido(errores, "razonSocial", razonSocial, "Ingresá la razón social.");
        if (!DonanteForm.tieneValor(cuit) || !cuit.trim().matches("\\d{2}-?\\d{8}-?\\d")) {
            errores.put("cuit", "Ingresá un CUIT válido, por ejemplo 30-12345678-9.");
        }
        DonanteForm.requerido(errores, "tipoJuridico", tipoJuridico, "Elegí el tipo de organización.");
        DonanteForm.requerido(errores, "rubro", rubro, "Contá qué tipo de entidad es, por ejemplo Comedor infantil.");
        DonanteForm.requerido(errores, "calle", calle, "Ingresá la dirección.");
        DonanteForm.requerido(errores, "localidad", localidad, "Ingresá la localidad o barrio.");
        DonanteForm.requerido(errores, "telefono", telefono, "Ingresá un teléfono de contacto.");
        if (!DonanteForm.tieneValor(correo) || !correo.trim().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            errores.put("correo", "Ingresá un correo institucional válido: es el usuario para ingresar.");
        }
        return errores;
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
