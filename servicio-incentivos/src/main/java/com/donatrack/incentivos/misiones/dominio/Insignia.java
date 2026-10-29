package com.donatrack.incentivos.misiones.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "insignia")
public class Insignia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_insignia")
    private Long id;

    @Column(name = "nombre", nullable = false, length = 50)
    private String textoDescriptivo;

    /** Requerido por JPA. */
    protected Insignia() {
    }

    public Insignia(String textoDescriptivo) {
        this.textoDescriptivo = textoDescriptivo;
    }

    public Long getId() {
        return id;
    }

    public String getTextoDescriptivo() {
        return textoDescriptivo;
    }

    public void setTextoDescriptivo(String textoDescriptivo) {
        this.textoDescriptivo = textoDescriptivo;
    }
}
