package com.donaciones.serviciodonacionesydonantes.persona.models;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;

public class PersonaHumana extends Persona {
    private String nombre;
    private String apellido;
    private LocalDate fechaNacimiento;
    private Genero genero;

    public PersonaHumana(List<Contacto> contactos, Direccion direccion, Documento documento,
            String nombre, String apellido, LocalDate fechaNacimiento, Genero genero) {
        super(contactos, direccion, documento);
        this.nombre = nombre;
        this.apellido = apellido;
        this.fechaNacimiento = fechaNacimiento;
        this.genero = genero;
    }

    public String getNombre() {
        return this.nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellido() {
        return this.apellido;
    }

    public void setApellido(String apellido) {
        this.apellido = apellido;
    }

    public LocalDate getFechaNacimiento() {
        return this.fechaNacimiento;
    }

    public void setFechaNacimiento(LocalDate fechaNacimiento) {
        this.fechaNacimiento = fechaNacimiento;
    }

    public Genero getGenero() {
        return this.genero;
    }

    public void setGenero(Genero genero) {
        this.genero = genero;
    }

    public int calcularEdad() {
        return Period.between(this.fechaNacimiento, LocalDate.now()).getYears();
    }
}