package com.donaciones.serviciodonacionesydonantes.donante.services;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.models.donanteModel.Contacto;
import com.donaciones.serviciodonacionesydonantes.models.donanteModel.Direccion;
import com.donaciones.serviciodonacionesydonantes.models.donanteModel.Donante;
import com.donaciones.serviciodonacionesydonantes.models.donanteModel.Persona;
import com.donaciones.serviciodonacionesydonantes.models.donanteModel.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.models.donanteModel.PersonaJuridica;
import com.donaciones.serviciodonacionesydonantes.models.enums.Genero;
import com.donaciones.serviciodonacionesydonantes.models.enums.TipoContacto;
import com.donaciones.serviciodonacionesydonantes.models.enums.TipoDocumento;
import com.donaciones.serviciodonacionesydonantes.models.enums.TipoJuridico;

public class ImportacionDonantesService {
   
    private DonanteService gestorDonantes;

    public ImportacionDonantesService(DonanteService gestorDonantes) {
        this.gestorDonantes = gestorDonantes;
    }

    public void importar(String archivo) throws IOException {
        List<String> lineas = Files.readAllLines(Path.of(archivo));

        for (int i = 1; i < lineas.size(); i++) {
            String linea = lineas.get(i).trim();
            if (linea.isEmpty()) continue;

            String[] columnas = linea.split(",");
            if (columnas.length < 5) continue;

            String tipoPersona = columnas[0].trim().toUpperCase();
            TipoDocumento tipoDocumento = TipoDocumento.valueOf(columnas[1].trim().toUpperCase());
            String documento = columnas[2].trim();
            String nombreORazonSocial = columnas[3].trim();
            String email = columnas[4].trim();
            String telefono = columnas.length > 5 ? columnas[5].trim() : null;

            Donante donanteExistente = gestorDonantes.buscarPorEmail(email);

            if (donanteExistente != null) {
                actualizarDatosPersona(donanteExistente.getPersona(), tipoDocumento,
                        documento, nombreORazonSocial);
            } else {
                Contacto mail = new Contacto(TipoContacto.MAIL, email);
                List<Contacto> contactos = new ArrayList<>();
                contactos.add(mail);
                if (telefono != null && !telefono.isEmpty()) {
                    contactos.add(new Contacto(TipoContacto.TELEFONO_FIJO, telefono));
                }

                Persona persona;
                if ("HUMANA".equals(tipoPersona)) {
                    String[] partes = nombreORazonSocial.split(" ", 2);
                    persona = new PersonaHumana(contactos, mail, tipoDocumento, documento,
                            partes[0], partes.length > 1 ? partes[1] : "",
                            null, Genero.OTRO,
                            new Direccion("", 0, "", "", "", "", ""));
                } else {
                    persona = new PersonaJuridica(contactos, mail, tipoDocumento, documento,
                            nombreORazonSocial, new ArrayList<>(), TipoJuridico.ONG, "");
                }

                gestorDonantes.crear(new Donante(persona, new ArrayList<>()));
            }
        }
    }

    private void actualizarDatosPersona(Persona persona, TipoDocumento tipoDocumento,
            String documento, String nombreORazonSocial) {
        persona.setTipoDocumento(tipoDocumento);
        persona.setDocumento(documento);
        if (persona instanceof PersonaHumana humana) {
            String[] partes = nombreORazonSocial.split(" ", 2);
            humana.setNombre(partes[0]);
            if (partes.length > 1) humana.setApellido(partes[1]);
        } else if (persona instanceof PersonaJuridica juridica) {
            juridica.setRazonSocial(nombreORazonSocial);
        }
    }

    public DonanteService getGestorDonantes() { return gestorDonantes; }
    public void setGestorDonantes(DonanteService gestorDonantes) { this.gestorDonantes = gestorDonantes; }
}
