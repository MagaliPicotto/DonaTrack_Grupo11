package com.donaciones.serviciodonacionesydonantes.responses;

public class EntidadRes {
    private int id;
    private String razonSocial;
    private String cuit;
    private String rubro;
    private String email;
    private String telefono;
    private String direccion;

    public EntidadRes() {}

    public EntidadRes(int id, String razonSocial, String cuit, String rubro,
                      String email, String telefono, String direccion) {
        this.id = id;
        this.razonSocial = razonSocial;
        this.cuit = cuit;
        this.rubro = rubro;
        this.email = email;
        this.telefono = telefono;
        this.direccion = direccion;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getRazonSocial() { return razonSocial; }
    public void setRazonSocial(String razonSocial) { this.razonSocial = razonSocial; }

    public String getCuit() { return cuit; }
    public void setCuit(String cuit) { this.cuit = cuit; }

    public String getRubro() { return rubro; }
    public void setRubro(String rubro) { this.rubro = rubro; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
}
