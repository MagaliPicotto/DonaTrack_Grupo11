
package com.donaciones.serviciodonacionesydonantes.services;

import java.util.ArrayList;


public class DonanteService {
    
    private List<Donante> donantes;
    private GestorImportacionDonantes importador;

    public DonanteService() {
        this.donantes = new ArrayList<>();
        this.importador = new GestorImportacionDonantes(this);
    }

    public void crear(Donante donante) {
        this.donantes.add(donante);
    }

    public void modificar(Donante donante) {
    }

    public void eliminar(Donante donante) {
        this.donantes.remove(donante);
    }

    public List<Donante> obtener() {
        return new ArrayList<>(this.donantes);
    }

    public Donante buscarPorEmail(String email) {
        for (Donante donante : this.donantes) {
            for (Contacto contacto : donante.getPersona().getContactos()) {
                if (contacto.getTipo() == TipoContacto.MAIL
                        && contacto.getDetalle().equalsIgnoreCase(email)) {
                    return donante;
                }
            }
        }
        return null;
    }

    public void importarDonantesCSV(String archivo) throws IOException {
        this.importador.importar(archivo);
    }

    public List<Donante> getDonantes() { return donantes; }
    public void setDonantes(List<Donante> donantes) { this.donantes = donantes; }
    public GestorImportacionDonantes getImportador() { return importador; }
    public void setImportador(GestorImportacionDonantes importador) { this.importador = importador; }
}
