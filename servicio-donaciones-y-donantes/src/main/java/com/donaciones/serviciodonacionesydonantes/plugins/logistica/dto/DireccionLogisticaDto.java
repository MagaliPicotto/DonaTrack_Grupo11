package com.donaciones.serviciodonacionesydonantes.plugins.logistica.dto;

public class DireccionLogisticaDto {
    private String calle;
    private int numero;
    private String ciudad;
    private String provincia;
    private String pais;
    private String departamento;
    private String codigoPostal;

    public DireccionLogisticaDto() {
    }

    public DireccionLogisticaDto(
        String calle,
        int numero,
        String ciudad,
        String provincia,
        String pais,
        String departamento,
        String codigoPostal
    ) {
        this.calle = calle;
        this.numero = numero;
        this.ciudad = ciudad;
        this.provincia = provincia;
        this.pais = pais;
        this.departamento = departamento;
        this.codigoPostal = codigoPostal;
    }

    public String getCalle() { return calle; }
    public int getNumero() { return numero; }
    public String getCiudad() { return ciudad; }
    public String getProvincia() { return provincia; }
    public String getPais() { return pais; }
    public String getDepartamento() { return departamento; }
    public String getCodigoPostal() { return codigoPostal; }
}
