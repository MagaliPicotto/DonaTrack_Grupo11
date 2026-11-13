package com.donatrack.cliente.publico.formularios;

/** Formulario de inicio de sesión. La contraseña nunca se devuelve a la vista. */
public class LoginForm {

    private String email;
    private String contrasena;

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getContrasena() { return contrasena; }
    public void setContrasena(String contrasena) { this.contrasena = contrasena; }

}
