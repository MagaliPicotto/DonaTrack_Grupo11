package com.donaciones.serviciodonacionesydonantes.foto;

/** Tipo de foto: define la subcarpeta donde se guarda y el tramo de la URL (/fotos/{ruta}/{nombre}). */
public enum TipoFoto {
    BIENES("bienes", "fotosBienes"),
    RECEPCION("recepcion", "fotosRecepcion");

    private final String ruta;
    private final String carpeta;

    TipoFoto(String ruta, String carpeta) {
        this.ruta = ruta;
        this.carpeta = carpeta;
    }

    public String ruta() {
        return this.ruta;
    }

    public String carpeta() {
        return this.carpeta;
    }
}
