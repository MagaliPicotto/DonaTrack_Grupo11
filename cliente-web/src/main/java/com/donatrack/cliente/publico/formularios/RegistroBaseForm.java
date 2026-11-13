package com.donatrack.cliente.publico.formularios;

/** Campos comunes a los tres registros: dirección, contactos, contraseña y aceptación de términos. */
public abstract class RegistroBaseForm {

    private DireccionForm direccion = new DireccionForm();
    private ContactosForm contacto = new ContactosForm();
    private String contrasena;
    private String confirmacion;
    private boolean aceptaTerminos;

    /** Las contraseñas nunca se devuelven a la vista al mostrar errores. */
    public void limpiarContrasenas() {
        contrasena = null;
        confirmacion = null;
    }

    public DireccionForm getDireccion() { return direccion; }
    public void setDireccion(DireccionForm direccion) { this.direccion = direccion; }
    public ContactosForm getContacto() { return contacto; }
    public void setContacto(ContactosForm contacto) { this.contacto = contacto; }
    public String getContrasena() { return contrasena; }
    public void setContrasena(String contrasena) { this.contrasena = contrasena; }
    public String getConfirmacion() { return confirmacion; }
    public void setConfirmacion(String confirmacion) { this.confirmacion = confirmacion; }
    public boolean isAceptaTerminos() { return aceptaTerminos; }
    public void setAceptaTerminos(boolean aceptaTerminos) { this.aceptaTerminos = aceptaTerminos; }

}
