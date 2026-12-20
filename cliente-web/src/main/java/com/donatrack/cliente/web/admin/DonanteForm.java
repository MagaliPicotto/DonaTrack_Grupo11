package com.donatrack.cliente.web.admin;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Datos del formulario de alta y edición de donante (R3 y R15). Persona humana o jurídica;
 * la jurídica incluye rubro y representantes. Lo usan el alta del admin y el registro público (con las mismas
 * validaciones y el mismo cuerpo para donaciones, ver {@link AdminApiRest#cuerpoDonante}).
 */
public class DonanteForm {

    public static final String HUMANA = "humana";
    public static final String JURIDICA = "juridica";

    private String tipo = HUMANA;
    private String nombre;
    private String apellido;
    private String fechaNacimiento;
    private String genero;
    private String tipoDocumento = "DNI";
    private String numeroDocumento;
    private String razonSocial;
    private String cuit;
    private String tipoJuridico;
    private String rubro;
    private String calle;
    private String altura;
    private String ciudad;
    private String provincia;
    private String correo;
    private String telefono;
    private String whatsapp;
    private String contactoPredeterminado = "MAIL";
    private List<RepresentanteForm> representantes = new ArrayList<>(List.of(new RepresentanteForm()));

    public boolean esJuridica() {
        return JURIDICA.equals(tipo);
    }

    /** "juridica" si se eligió esa pestaña; cualquier otro valor es "humana". */
    public static String tipoValido(String tipo) {
        return JURIDICA.equalsIgnoreCase(tipo) ? JURIDICA : HUMANA;
    }

    // ------------------------------------------------------------ para mostrar (detalle del donante)
    // El detalle muestra este mismo formulario, el que carga la edición: así se ven los mismos datos en los dos.

    public String documentoTexto() {
        return esJuridica() ? "CUIT " + valorOGuion(cuit) : etiqueta(AdminDatos.opcionesTipoDocumento(), tipoDocumento) + " "
                + valorOGuion(numeroDocumento);
    }

    public String fechaNacimientoTexto() {
        return fechaNacimiento != null && fechaNacimiento.matches("\\d{4}-\\d{2}-\\d{2}")
                ? fechaNacimiento.substring(8) + "/" + fechaNacimiento.substring(5, 7) + "/" + fechaNacimiento.substring(0, 4)
                : null;
    }

    public String generoTexto() {
        return tieneValor(genero) ? etiqueta(AdminDatos.opcionesGenero(), genero) : null;
    }

    public String tipoJuridicoTexto() {
        return tieneValor(tipoJuridico) ? etiqueta(AdminDatos.opcionesTipoJuridico(), tipoJuridico) : null;
    }

    public String contactoPredeterminadoTexto() {
        return etiqueta(AdminDatos.opcionesContacto(), tieneValor(contactoPredeterminado) ? contactoPredeterminado : "MAIL");
    }

    /** Calle y altura, ciudad y provincia (lo que esté cargado). */
    public String direccionTexto() {
        String calleYAltura = String.join(" ", java.util.stream.Stream.of(calle, altura).filter(DonanteForm::tieneValor).toList());
        String texto = String.join(", ", java.util.stream.Stream.of(calleYAltura, ciudad, provincia).filter(DonanteForm::tieneValor).toList());
        return texto.isEmpty() ? null : texto;
    }

    private static String etiqueta(List<com.donatrack.cliente.ui.Ui.Opcion> opciones, String valor) {
        return opciones.stream().filter(o -> o.valor().equals(valor)).map(com.donatrack.cliente.ui.Ui.Opcion::etiqueta)
                .findFirst().orElse(valor);
    }

    private static String valorOGuion(String valor) {
        return tieneValor(valor) ? valor.trim() : "—";
    }

    public static final String AGREGAR_REPRESENTANTE = "agregar-representante";
    public static final String QUITAR_REPRESENTANTE = "quitar-representante-";

    /**
     * Botones de los representantes (no guardan): "agregar-representante" suma uno vacío y "quitar-representante-N"
     * saca el N (siempre queda al menos uno). Devuelve false si la acción no es de representantes.
     */
    public boolean accionRepresentantes(String accion) {
        if (AGREGAR_REPRESENTANTE.equals(accion)) {
            representantes.add(new RepresentanteForm());
            return true;
        }
        if (accion == null || !accion.startsWith(QUITAR_REPRESENTANTE)) {
            return false;
        }
        try {
            int indice = Integer.parseInt(accion.substring(QUITAR_REPRESENTANTE.length()));
            if (indice >= 0 && indice < representantes.size()) {
                representantes.remove(indice);
            }
        } catch (NumberFormatException e) {
            // Índice inválido: se vuelve al formulario sin cambios.
        }
        if (representantes.isEmpty()) {
            representantes.add(new RepresentanteForm());
        }
        return true;
    }

    /** Campos con error (campo → mensaje); vacío si se puede guardar. */
    public Map<String, String> errores() {
        Map<String, String> errores = new LinkedHashMap<>();
        if (esJuridica()) {
            requerido(errores, "razonSocial", razonSocial, "Ingresá la razón social.");
            requerido(errores, "tipoJuridico", tipoJuridico, "Elegí el tipo de organización.");
            requerido(errores, "rubro", rubro, "Ingresá el rubro.");
            if (!tieneValor(cuit) || !cuit.trim().matches("\\d{2}-?\\d{8}-?\\d")) {
                errores.put("cuit", "Ingresá un CUIT válido, por ejemplo 30-12345678-9.");
            }
            for (int i = 0; i < representantes.size(); i++) {
                RepresentanteForm r = representantes.get(i);
                if (!tieneValor(r.getNombre()) || !tieneValor(r.getApellido()) || !tieneValor(r.getDocumento())) {
                    errores.put("representante" + i, "Completá nombre, apellido y documento del representante.");
                }
            }
        } else {
            requerido(errores, "nombre", nombre, "Ingresá el nombre.");
            requerido(errores, "apellido", apellido, "Ingresá el apellido.");
            requerido(errores, "numeroDocumento", numeroDocumento, "Ingresá el número de documento.");
        }
        requerido(errores, "calle", calle, "Ingresá la calle.");
        requerido(errores, "altura", altura, "Ingresá la altura.");
        requerido(errores, "ciudad", ciudad, "Ingresá la ciudad.");
        if (!tieneValor(correo) || !correo.trim().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            errores.put("correo", "Ingresá un correo válido: es el usuario para ingresar.");
        }
        if ("WHATSAPP".equals(contactoPredeterminado) && !tieneValor(whatsapp)) {
            errores.put("whatsapp", "Para avisar por WhatsApp necesitamos el número.");
        }
        if ("SMS".equals(contactoPredeterminado) && !tieneValor(telefono)) {
            errores.put("telefono", "Para avisar por SMS necesitamos el teléfono.");
        }
        return errores;
    }

    static boolean tieneValor(String valor) {
        return valor != null && !valor.isBlank();
    }

    static void requerido(Map<String, String> errores, String campo, String valor, String mensaje) {
        if (!tieneValor(valor)) {
            errores.put(campo, mensaje);
        }
    }

    public static class RepresentanteForm {
        private String nombre;
        private String apellido;
        private String tipoDocumento = "DNI";
        private String documento;
        private String fechaNacimiento;
        private String genero;

        public String getNombre() { return nombre; }
        public void setNombre(String nombre) { this.nombre = nombre; }
        public String getApellido() { return apellido; }
        public void setApellido(String apellido) { this.apellido = apellido; }
        public String getTipoDocumento() { return tipoDocumento; }
        public void setTipoDocumento(String tipoDocumento) { this.tipoDocumento = tipoDocumento; }
        public String getDocumento() { return documento; }
        public void setDocumento(String documento) { this.documento = documento; }
        public String getFechaNacimiento() { return fechaNacimiento; }
        public void setFechaNacimiento(String fechaNacimiento) { this.fechaNacimiento = fechaNacimiento; }
        public String getGenero() { return genero; }
        public void setGenero(String genero) { this.genero = genero; }
    }

    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getApellido() { return apellido; }
    public void setApellido(String apellido) { this.apellido = apellido; }
    public String getFechaNacimiento() { return fechaNacimiento; }
    public void setFechaNacimiento(String fechaNacimiento) { this.fechaNacimiento = fechaNacimiento; }
    public String getGenero() { return genero; }
    public void setGenero(String genero) { this.genero = genero; }
    public String getTipoDocumento() { return tipoDocumento; }
    public void setTipoDocumento(String tipoDocumento) { this.tipoDocumento = tipoDocumento; }
    public String getNumeroDocumento() { return numeroDocumento; }
    public void setNumeroDocumento(String numeroDocumento) { this.numeroDocumento = numeroDocumento; }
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
    public String getAltura() { return altura; }
    public void setAltura(String altura) { this.altura = altura; }
    public String getCiudad() { return ciudad; }
    public void setCiudad(String ciudad) { this.ciudad = ciudad; }
    public String getProvincia() { return provincia; }
    public void setProvincia(String provincia) { this.provincia = provincia; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getWhatsapp() { return whatsapp; }
    public void setWhatsapp(String whatsapp) { this.whatsapp = whatsapp; }
    public String getContactoPredeterminado() { return contactoPredeterminado; }
    public void setContactoPredeterminado(String contactoPredeterminado) { this.contactoPredeterminado = contactoPredeterminado; }
    public List<RepresentanteForm> getRepresentantes() { return representantes; }
    public void setRepresentantes(List<RepresentanteForm> representantes) { this.representantes = representantes; }

}
