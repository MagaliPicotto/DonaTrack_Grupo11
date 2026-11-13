package com.donatrack.cliente.publico.formularios;

/**
 * Medios de contacto (ContactoDto: MAIL, SMS, WHATSAPP).
 * {@code preferido} indica cuál se envía con esPredeterminado=true.
 */
public class ContactosForm {

    private String email;
    private String telefono;
    private String whatsapp;
    private String preferido = "MAIL";

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getWhatsapp() { return whatsapp; }
    public void setWhatsapp(String whatsapp) { this.whatsapp = whatsapp; }
    public String getPreferido() { return preferido; }
    public void setPreferido(String preferido) { this.preferido = preferido; }

}
