
package com.donaciones.serviciodonacionesydonantes.services;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.models.donanteModel.Contacto;
import com.donaciones.serviciodonacionesydonantes.models.donanteModel.Donante;
import com.donaciones.serviciodonacionesydonantes.models.enums.TipoContacto;


@Service
public class DonanteService {
    
    private List<Donante> donantes;
    private ImportacionDonantesService importador;

    public DonanteService() {
        this.donantes = new ArrayList<>();
        this.importador = new ImportacionDonantesService(this);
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
    public ImportacionDonantesService getImportador() { return importador; }
    public void setImportador(ImportacionDonantesService importador) { this.importador = importador; }

    public Donante getDonanteById(String id) {
        throw new UnsupportedOperationException("Not supported yet.");
    }
}
