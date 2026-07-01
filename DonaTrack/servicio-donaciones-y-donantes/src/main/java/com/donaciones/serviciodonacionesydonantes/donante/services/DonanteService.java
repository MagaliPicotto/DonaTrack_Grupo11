package com.donaciones.serviciodonacionesydonantes.donante.services;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.donante.dto.CrearDonanteDTO;
import com.donaciones.serviciodonacionesydonantes.persona.models.Contacto;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoContacto;
import com.donaciones.serviciodonacionesydonantes.plugins.NotificacionClient;

@Service
public class DonanteService {

    private List<Donante> donantes;
    private ImportacionDonantesService importador;

    @Value("${app.inactividad.dias}")
    private int diasInactividad;

    public DonanteService() {
        this.donantes = new ArrayList<>();
        this.importador = new ImportacionDonantesService(this);
    }

    @Scheduled(cron = "${app.inactividad.cron}")
    public void notificarDonantesInactivos() {
        NotificacionClient notificacionClient = new NotificacionClient();

        for (Donante donante : donantes) {
            if (donante.getDonaciones().isEmpty()
                    || !donante.estaInactivoHace(diasInactividad)
                    || donante.isNotificadoPorInactividad()) {
                continue;
            }

            try {
                Long idDestinatario = Long.parseLong(donante.getPersona().getDocumento().getDetalle());
                String mensaje = "Hace más de " + diasInactividad
                        + " días que no realizás una donación. ¡Tu ayuda puede hacer la diferencia!";

                notificacionClient.enviarNotificacion(idDestinatario, mensaje);
                donante.setNotificadoPorInactividad(true);
            } catch (RuntimeException e) {
            }
        }
    }

    public void crearDonante(CrearDonanteDTO request) {
        
        switch (request.tipoPersona().toUpperCase()) {
            case "HUMANA" -> {
                PersonaHumana personaHumana = new PersonaHumana(request.personaGenerica().contactos(), request.personaGenerica().direccion(), request.personaGenerica().documento(), request.personaHumana().nombre(), request.personaHumana().apellido(), request.personaHumana().fechaNacimiento(), request.personaHumana().genero());
            }
            case "JURIDICA" -> {
                donante = new Donante(request.personaJuridica().razonSocial(), request.personaGenerica().documento(), request.personaGenerica().contactos());
            }
            default -> throw new IllegalArgumentException("Tipo de persona no válido: " + request.tipoPersona());
        }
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
