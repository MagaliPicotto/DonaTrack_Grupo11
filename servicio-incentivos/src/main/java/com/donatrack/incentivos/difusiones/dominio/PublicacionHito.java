package com.donatrack.incentivos.difusiones.dominio;

import java.time.LocalDateTime;

import com.donatrack.incentivos.misiones.dominio.Insignia;
import com.donatrack.incentivos.misiones.dominio.Mision;
import com.donatrack.incentivos.perfil.dominio.PerfilIncentivo;

public class PublicacionHito {

    private int numero;
    private PerfilIncentivo perfil;
    private Mision mision;
    private Insignia insignia;
    private String textoPromptImagen;
    private String descripcionPublicacion;
    private String imagenGeneradaUrl;
    private String urlPublicacion;
    private EstadoPublicacionHito estado;
    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaPublicacion;
    private String mensajeError;
    private RedSocial redSocial;

    public PublicacionHito(
        int numero,
        PerfilIncentivo perfil,
        Mision mision,
        Insignia insignia,
        String textoPromptImagen,
        String descripcionPublicacion,
        String imagenGeneradaUrl,
        String urlPublicacion,
        EstadoPublicacionHito estado,
        LocalDateTime fechaCreacion,
        LocalDateTime fechaPublicacion,
        String mensajeError,
        RedSocial redSocial
    ) {
        this.numero = numero;
        this.perfil = perfil;
        this.mision = mision;
        this.insignia = insignia;
        this.textoPromptImagen = textoPromptImagen;
        this.descripcionPublicacion = descripcionPublicacion;
        this.imagenGeneradaUrl = imagenGeneradaUrl;
        this.urlPublicacion = urlPublicacion;
        this.estado = estado;
        this.fechaCreacion = fechaCreacion;
        this.fechaPublicacion = fechaPublicacion;
        this.mensajeError = mensajeError;
        this.redSocial = redSocial;
    }

    public int getNumero() {
        return numero;
    }

    public void setNumero(int numero) {
        this.numero = numero;
    }

    public PerfilIncentivo getPerfil() {
        return perfil;
    }

    public void setPerfil(PerfilIncentivo perfil) {
        this.perfil = perfil;
    }

    public Mision getMision() {
        return mision;
    }

    public void setMision(Mision mision) {
        this.mision = mision;
    }

    public Insignia getInsignia() {
        return insignia;
    }

    public void setInsignia(Insignia insignia) {
        this.insignia = insignia;
    }

    public String getTextoPromptImagen() {
        return textoPromptImagen;
    }

    public void setTextoPromptImagen(String textoPromptImagen) {
        this.textoPromptImagen = textoPromptImagen;
    }

    public String getDescripcionPublicacion() {
        return descripcionPublicacion;
    }

    public void setDescripcionPublicacion(String descripcionPublicacion) {
        this.descripcionPublicacion = descripcionPublicacion;
    }

    public String getImagenGeneradaUrl() {
        return imagenGeneradaUrl;
    }

    public void setImagenGeneradaUrl(String imagenGeneradaUrl) {
        this.imagenGeneradaUrl = imagenGeneradaUrl;
    }

    public String getUrlPublicacion() {
        return urlPublicacion;
    }

    public void setUrlPublicacion(String urlPublicacion) {
        this.urlPublicacion = urlPublicacion;
    }

    public EstadoPublicacionHito getEstado() {
        return estado;
    }

    public void setEstado(EstadoPublicacionHito estado) {
        this.estado = estado;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public LocalDateTime getFechaPublicacion() {
        return fechaPublicacion;
    }

    public void setFechaPublicacion(LocalDateTime fechaPublicacion) {
        this.fechaPublicacion = fechaPublicacion;
    }

    public String getMensajeError() {
        return mensajeError;
    }

    public void setMensajeError(String mensajeError) {
        this.mensajeError = mensajeError;
    }

    public RedSocial getRedSocial() {
        return redSocial;
    }

    public void setRedSocial(RedSocial redSocial) {
        this.redSocial = redSocial;
    }

    public String generarPromptImagen(String nombre, String apellido) {
        String nombreCompleto = ((nombre == null ? "" : nombre) + " " + (apellido == null ? "" : apellido)).trim();
        String descripcionMision = mision == null ? "hito solidario" : mision.getDescripcion();
        String descripcionInsignia = insignia == null ? "insignia solidaria" : insignia.getTextoDescriptivo();
        this.textoPromptImagen = "Crear una imagen inspiradora para celebrar que "
            + (nombreCompleto.isBlank() ? "el donante" : nombreCompleto)
            + " completo la mision '"
            + descripcionMision
            + "' y obtuvo la insignia '"
            + descripcionInsignia
            + "'.";
        return this.textoPromptImagen;
    }

    public void registrarImagenGenerada(String imagenUrl) {
        this.imagenGeneradaUrl = imagenUrl;
        this.estado = EstadoPublicacionHito.IMAGEN_GENERADA;
        this.mensajeError = null;
    }

    public void registrarResultadoPublicacion(EstadoPublicacionHito estado, String mensajeError, String urlPublicacion) {
        this.urlPublicacion = urlPublicacion;
        this.estado = estado;
        this.mensajeError = mensajeError;

        if (EstadoPublicacionHito.PUBLICADA.equals(estado)) {
            this.fechaPublicacion = LocalDateTime.now();
            this.mensajeError = null;
        }
    }

    public String generarDescripcionPublicacion(String nombre, String apellido) {
        String nombreCompleto = ((nombre == null ? "" : nombre) + " " + (apellido == null ? "" : apellido)).trim();
        String descripcionMision = mision == null ? "un nuevo hito" : mision.getDescripcion();
        String descripcionInsignia = insignia == null ? "una nueva insignia" : insignia.getTextoDescriptivo();
        this.descripcionPublicacion = "Felicitamos a "
            + (nombreCompleto.isBlank() ? "el donante" : nombreCompleto)
            + " por completar "
            + descripcionMision
            + " y alcanzar "
            + descripcionInsignia
            + ".";
        return this.descripcionPublicacion;
    }
}
