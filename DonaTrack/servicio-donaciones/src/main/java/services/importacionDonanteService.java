package services;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import enums.Genero;
import enums.TipoContacto;
import enums.TipoDocumento;
import enums.TipoJuridico;
import personas.Contacto;
import personas.Direccion;
import personas.Donante;
import personas.Persona;
import personas.PersonaHumana;
import personas.PersonaJuridica;

public class importacionDonanteService {
    private donacionService gestorDonantes;

    public importacionDonanteService(donacionService gestorDonantes) {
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

            Donante donanteExistente = donacionService.buscarPorEmail(email);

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

                DonanteService.crear(new Donante(persona, new ArrayList<>()));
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

    public GestorDonantes getGestorDonantes() { return gestorDonantes; }
    public void setGestorDonantes(GestorDonantes gestorDonantes) { this.gestorDonantes = gestorDonantes; }
}

