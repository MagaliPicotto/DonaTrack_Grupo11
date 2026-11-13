package com.donatrack.cliente.publico.formularios;

/**
 * Persona representante. En la persona jurídica se piden los datos de PersonaHumanaRequestDTO
 * (nombre, apellido, fecha de nacimiento, género) y su email; en la entidad, nombre y email.
 */
public class RepresentanteForm {

    private String nombre;
    private String apellido;
    private String fechaNacimiento;
    private String genero;
    private String email;

    /** true si no se cargó ningún dato en la fila. */
    public boolean estaVacio() {
        return vacio(nombre) && vacio(apellido) && vacio(fechaNacimiento) && vacio(genero) && vacio(email);
    }

    private static boolean vacio(String valor) {
        return valor == null || valor.isBlank();
    }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getApellido() { return apellido; }
    public void setApellido(String apellido) { this.apellido = apellido; }
    public String getFechaNacimiento() { return fechaNacimiento; }
    public void setFechaNacimiento(String fechaNacimiento) { this.fechaNacimiento = fechaNacimiento; }
    public String getGenero() { return genero; }
    public void setGenero(String genero) { this.genero = genero; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

}
