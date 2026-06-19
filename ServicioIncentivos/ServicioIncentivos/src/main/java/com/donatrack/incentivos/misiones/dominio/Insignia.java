package com.donatrack.incentivos.misiones.dominio;

import java.util.Objects;

public class Insignia {

    private String textoDescriptivo;

    public Insignia(String textoDescriptivo) {
        this.textoDescriptivo = textoDescriptivo;
    }

    public String getTextoDescriptivo() {
        return textoDescriptivo;
    }

    public void setTextoDescriptivo(String textoDescriptivo) {
        this.textoDescriptivo = textoDescriptivo;
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (!(object instanceof Insignia insignia)) {
            return false;
        }
        return Objects.equals(textoDescriptivo, insignia.textoDescriptivo);
    }

    @Override
    public int hashCode() {
        return Objects.hash(textoDescriptivo);
    }
}
