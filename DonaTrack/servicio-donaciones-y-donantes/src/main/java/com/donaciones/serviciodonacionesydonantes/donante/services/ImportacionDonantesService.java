package com.donaciones.serviciodonacionesydonantes.donante.services;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.persona.models.Contacto;
import com.donaciones.serviciodonacionesydonantes.persona.models.Direccion;
import com.donaciones.serviciodonacionesydonantes.persona.models.Documento;
import com.donaciones.serviciodonacionesydonantes.persona.models.Genero;
import com.donaciones.serviciodonacionesydonantes.persona.models.Persona;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoContacto;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoJuridico;

@Service
public class ImportacionDonantesService {

    private DonanteService donanteService;

    public ImportacionDonantesService(DonanteService donanteService) {
        this.donanteService = donanteService;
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

            Donante donanteExistente = donanteService.buscarPorEmail(email);

            if (donanteExistente != null) {
                actualizarDatosPersona(donanteExistente.getPersona(), tipoDocumento, documento, nombreORazonSocial);
            } else {
                Donante nuevoDonante = construirDonante(tipoPersona, tipoDocumento, documento, nombreORazonSocial, email, telefono);
                donanteService.getDonantes().add(nuevoDonante);
            }
        }
    }

    private Donante construirDonante(String tipoPersona, TipoDocumento tipoDocumento, String documento,
                                     String nombreORazonSocial, String email, String telefono) {
        List<Contacto> contactos = construirContactos(email, telefono);
        Documento doc = new Documento(tipoDocumento, documento);

        Persona persona = switch (tipoPersona) {
            case "HUMANA" -> construirPersonaHumana(contactos, doc, nombreORazonSocial);
            case "JURIDICA" -> construirPersonaJuridica(contactos, doc, nombreORazonSocial);
            default -> throw new IllegalArgumentException("Tipo de persona no válido: " + tipoPersona);
        };

        return new Donante(persona, new ArrayList<>(), donanteService.getDonantes().size() + 1);
    }

    private PersonaHumana construirPersonaHumana(List<Contacto> contactos, Documento documento,
                                                  String nombreCompleto) {
        String[] partes = nombreCompleto.split(" ", 2);
        return new PersonaHumana(
                contactos,
                new Direccion("", 0, "", "", "", "", ""),
                documento,
                partes[0],
                partes.length > 1 ? partes[1] : "",
                null,
                Genero.OTRO
        );
    }

    private PersonaJuridica construirPersonaJuridica(List<Contacto> contactos, Documento documento,
                                                      String razonSocial) {
        return new PersonaJuridica(
                contactos,
                new Direccion("", 0, "", "", "", "", ""),
                documento,
                razonSocial,
                new ArrayList<>(),
                TipoJuridico.ONG,
                ""
        );
    }

    private List<Contacto> construirContactos(String email, String telefono) {
        List<Contacto> contactos = new ArrayList<>();
        contactos.add(new Contacto(TipoContacto.MAIL, email, true));
        if (telefono != null && !telefono.isEmpty()) {
            contactos.add(new Contacto(TipoContacto.MAIL, telefono, false));
        }
        return contactos;
    }

    private void actualizarDatosPersona(Persona persona, TipoDocumento tipoDocumento,
                                         String documento, String nombreORazonSocial) {
        persona.getDocumento().setTipo(tipoDocumento);
        persona.getDocumento().setDetalle(documento);

        if (persona instanceof PersonaHumana humana) {
            String[] partes = nombreORazonSocial.split(" ", 2);
            humana.setNombre(partes[0]);
            if (partes.length > 1) humana.setApellido(partes[1]);
        } else if (persona instanceof PersonaJuridica juridica) {
            juridica.setRazonSocial(nombreORazonSocial);
        }
    }

    public DonanteService getDonanteService() { return donanteService; }
    public void setDonanteService(DonanteService donanteService) { this.donanteService = donanteService; }
}