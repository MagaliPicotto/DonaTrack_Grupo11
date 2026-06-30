package com.donaciones.serviciodonacionesydonantes.entidad.dto;

public class EntidadBeneficiariaDto {
    private String razonSocial;
    private String tipo;
    private String rubro;
    private String tipoDocumento;
    private String detalleDocumento;
    private String direccion;

    public EntidadBeneficiariaDto() {}

    public EntidadBeneficiariaDto(String razonSocial, String tipo, String rubro, String tipoDocumento, String detalleDocumento, String direccion) {
        this.razonSocial = razonSocial;
        this.tipo = tipo;
        this.rubro = rubro;
        this.tipoDocumento = tipoDocumento;
        this.detalleDocumento = detalleDocumento;
        this.direccion = direccion;
    }

    public String getRazonSocial() {
        return razonSocial;
    }

    public String getTipo() {
        return tipo;
    }

    public String getRubro() {
        return rubro;
    }

    public String getTipoDocumento() {
        return tipoDocumento;
    }

    public String getDetalleDocumento() {
        return detalleDocumento;
    }

    public String getDireccion() {
        return direccion;
    }
}
