package com.donaciones.serviciodonacionesydonantes.bien.models;

import java.util.UUID;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;

public abstract class Bien {
    protected UUID id;

    protected Subcategoria subCategoria;
    protected String descripcion;
    protected Float cantidad;
    protected String rutaFoto;
    protected Float peso;
    protected Float altura;
    protected Float volumen;

    public Bien(Subcategoria subCategoria, String descripcion, Float cantidad, String rutaFoto) {
        this(subCategoria, descripcion, cantidad, rutaFoto, null, null, null);
    }

    public Bien(
        Subcategoria subCategoria,
        String descripcion,
        Float cantidad,
        String rutaFoto,
        Float peso,
        Float altura,
        Float volumen
    ) {
        this.id = UUID.randomUUID();
        this.subCategoria = subCategoria;
        this.descripcion = descripcion;
        setCantidad(cantidad);
        this.rutaFoto = rutaFoto;
        this.peso = peso;
        this.altura = altura;
        this.volumen = volumen;
    }

    public UUID getId() {
        return this.id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public boolean compararCon(Bien bien) {
        if (bien == null || this.subCategoria == null) {
            return false;
        }

        return this.subCategoria.compararCon(bien.subCategoria);
    }

    public Subcategoria getSubCategoria() {
        return subCategoria;
    }

    public void setSubCategoria(Subcategoria subCategoria) {
        this.subCategoria = subCategoria;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Float getCantidad() {
        return cantidad;
    }

    public void setCantidad(Float cantidad) {
        if (cantidad == null || this.subCategoria == null || this.subCategoria.getUnidadMedida() == null
                || !this.subCategoria.getUnidadMedida().admiteCantidad(cantidad)) {
            throw new IllegalArgumentException("La cantidad debe ser positiva y entera para la unidad UNIDAD");
        }
        this.cantidad = cantidad;
    }

    public String getRutaFoto() {
        return rutaFoto;
    }

    public void setRutaFoto(String rutaFoto) {
        this.rutaFoto = rutaFoto;
    }

    public Float getPeso() {
        return peso;
    }

    public void setPeso(Float peso) {
        this.peso = peso;
    }

    public Float getAltura() {
        return altura;
    }

    public void setAltura(Float altura) {
        this.altura = altura;
    }

    public Float getVolumen() {
        return volumen;
    }

    public void setVolumen(Float volumen) {
        this.volumen = volumen;
    }
}
