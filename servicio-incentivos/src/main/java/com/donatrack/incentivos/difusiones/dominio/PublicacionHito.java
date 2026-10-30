package com.donatrack.incentivos.difusiones.dominio;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import com.donatrack.incentivos.misiones.dominio.Insignia;
import com.donatrack.incentivos.misiones.dominio.Mision;
import com.donatrack.incentivos.perfil.dominio.PerfilIncentivo;

@Entity
@Table(name = "publicacion_hito")
public class PublicacionHito {

    // UUID y no secuencial: viaja a n8n y forma parte de URLs públicas (subida y descarga de la imagen).
    @Id
    @Column(name = "id_hito")
    private UUID id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_persona", nullable = false)
    private PerfilIncentivo perfil;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_mision")
    private Mision mision;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_insignia")
    private Insignia insignia;

    @Column(name = "texto_prompt_imagen", columnDefinition = "TEXT")
    private String textoPromptImagen;

    @Column(name = "descripcion_publicacion", columnDefinition = "TEXT")
    private String descripcionPublicacion;

    @Column(name = "imagen_generada_url", length = 500)
    private String imagenGeneradaUrl;

    @Column(name = "url_publicacion", length = 500)
    private String urlPublicacion;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 30)
    private EstadoPublicacionHito estado;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_publicacion")
    private LocalDateTime fechaPublicacion;

    @Column(name = "mensaje_error", columnDefinition = "TEXT")
    private String mensajeError;

    @Enumerated(EnumType.STRING)
    @Column(name = "red_social", nullable = false, length = 30)
    private RedSocial redSocial;

    /** Requerido por JPA. */
    protected PublicacionHito() {
    }

    public PublicacionHito(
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
        this.id = UUID.randomUUID();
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

    public UUID getId() {
        return id;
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

    public String generarPromptImagen(String nombreDonante) {
        String nombreCompleto = nombreDonante == null ? "" : nombreDonante.trim();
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

    public String generarDescripcionPublicacion(String nombreDonante) {
        String nombreCompleto = nombreDonante == null ? "" : nombreDonante.trim();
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
