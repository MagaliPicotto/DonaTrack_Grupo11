package com.donaciones.serviciodonacionesydonantes.persona.models;

import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import com.donaciones.serviciodonacionesydonantes.plugins.notificaciones.NotificacionClient;

/**
 * Tabla {@code donaciones.persona}. Las subclases ({@link PersonaHumana} y
 * {@link PersonaJuridica}) comparten la PK {@code id_persona} (herencia JOINED).
 */
@Entity
@Table(name = "persona")
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class Persona {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_persona")
    private UUID id;

    // contacto.id_persona: el dueño de la relación es Contacto.
    @OneToMany(mappedBy = "persona", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    private List<Contacto> contactos = new ArrayList<>();

    @ManyToOne(fetch = FetchType.EAGER, cascade = { CascadeType.PERSIST, CascadeType.MERGE })
    @JoinColumn(name = "id_direccion", nullable = false)
    private Direccion direccion;

    @Embedded
    private Documento documento;

    // Discriminador "a mano": columna tipo_persona_enum (FISICA/JURIDICA), la fija cada subclase.
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_persona", nullable = false, updatable = false)
    private TipoPersona tipoPersona;

    // Usuario de Keycloak (claim sub) con el que la persona ingresa. Null si todavía no tiene usuario
    // (cargada antes del login o representante de una jurídica). Una persona jurídica tiene un único usuario.
    @Column(name = "id_usuario", unique = true)
    private String idUsuario;

    protected Persona() {}

    protected Persona(TipoPersona tipoPersona, List<Contacto> contactos, Direccion direccion, Documento documento) {
        this.tipoPersona = tipoPersona;
        this.direccion = direccion;
        this.documento = documento;
        setContactos(contactos);
    }

    public UUID getId() { return this.id; }
    public TipoPersona getTipoPersona() { return this.tipoPersona; }
    public String getIdUsuario() { return this.idUsuario; }
    public void setIdUsuario(String idUsuario) { this.idUsuario = idUsuario; }
    public boolean tieneUsuario() { return this.idUsuario != null && !this.idUsuario.isBlank(); }

    /** Email del contacto MAIL (el primero, si hubiera más de uno), o null si no tiene. Es su email de ingreso. */
    public String emailDeContacto() {
        return this.contactos.stream()
            .filter(c -> c.getTipo() == TipoContacto.MAIL)
            .map(Contacto::getDetalle)
            .findFirst()
            .orElse(null);
    }
    /** Toda persona (humana o jurídica) tiene que tener un contacto MAIL: es su email de bienvenida y de ingreso. */
    public void exigirMail() {
        String email = emailDeContacto();
        if (email == null || email.isBlank()) {
            throw new SolicitudInvalidaException("La persona tiene que tener un contacto MAIL.");
        }
    }

    public List<Contacto> getContactos() { return this.contactos; }

    public void setContactos(List<Contacto> contactos) {
        List<Contacto> nuevos = contactos == null ? new ArrayList<>() : new ArrayList<>(contactos);
        this.contactos.clear();
        nuevos.forEach(this::agregarContacto);
    }

    public Direccion getDireccion() {
        return this.direccion;
    }

    public void setDireccion(Direccion direccion) {
        this.direccion = direccion;
    }

    public Documento getDocumento() {
        return this.documento;
    }

    public void setDocumento(Documento documento) {
        this.documento = documento;
    }

    public void agregarContacto(Contacto contacto) {
        contacto.setPersona(this);
        this.contactos.add(contacto);
    }

    public void eliminarContacto(Contacto contacto) {
        if (this.contactos.remove(contacto)) {
            contacto.setPersona(null);
        }
    }

    public Contacto obtenerContactoPredeterminado() {
        for (Contacto contacto : contactos) {
            if (contacto.esPredeterminado()) {
                return contacto;
            }
        }
        return null;
    }

    /** Envía el mensaje al contacto predeterminado. Devuelve false si la persona no tiene uno. */
    public boolean notificar(NotificacionClient notificador, String mensaje) {
        Contacto contacto = obtenerContactoPredeterminado();
        if (contacto == null) {
            return false;
        }
        notificador.enviarNotificacion(contacto, mensaje);
        return true;
    }

    public void cambiarContactoPredeterminado(TipoContacto tipo, String detalle) {
        Contacto predetActual = obtenerContactoPredeterminado();
        if (predetActual != null) {
            predetActual.toggleEsPredeterminado();
        }

        for (Contacto contacto : contactos) {
            if (contacto.getTipo() == tipo && contacto.getDetalle().equals(detalle)) {
                contacto.toggleEsPredeterminado();
                break;
            }
        }
    }
}
