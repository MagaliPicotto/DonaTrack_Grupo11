package com.donaciones.serviciodonacionesydonantes.donante.services;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.donante.dto.ContactoDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.CrearDonanteDTO;
import com.donaciones.serviciodonacionesydonantes.donante.dto.DireccionDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.DocumentoDto;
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

    public void crear(CrearDonanteDTO request) {
        Persona persona = construirPersona(request);
        Donante donante = new Donante(persona, new ArrayList<>(), donantes.size() + 1);
        this.donantes.add(donante);
    }

    public void modificar(int id, CrearDonanteDTO request) {
        Donante donante = buscarPorId(id);
        Persona persona = construirPersona(request);
        donante.setPersona(persona);
    }

    public void eliminar(int id) {
        Donante donante = buscarPorId(id);
        this.donantes.remove(donante);
    }

    public List<Donante> listar() {
        return new ArrayList<>(this.donantes);
    }

    public Donante buscarPorId(int id) {
        return donantes.stream()
                .filter(d -> d.getId() == id)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el donante con id: " + id));
    }

    public Donante buscarPorEmail(String email) {
        return donantes.stream()
                .filter(d -> d.getPersona().getContactos().stream()
                        .anyMatch(c -> c.getTipo() == TipoContacto.MAIL
                                && c.getDetalle().equalsIgnoreCase(email)))
                .findFirst()
                .orElse(null);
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

                //notificacionClient.enviarNotificacion(idDestinatario, mensaje);
                donante.setNotificadoPorInactividad(true);
            } catch (RuntimeException e) {
            }
        }
    }


    // — métodos privados —

    private Persona construirPersona(CrearDonanteDTO request) {
        List<Contacto> contactos = construirContactos(request.personaGenerica().contactos());
        Direccion direccion = construirDireccion(request.personaGenerica().direccion());
        Documento documento = construirDocumento(request.personaGenerica().documento());

        return switch (request.tipoPersona().toUpperCase()) {
            case "HUMANA" -> construirPersonaHumana(request, contactos, direccion, documento);
            case "JURIDICA" -> construirPersonaJuridica(request, contactos, direccion, documento);
            default -> throw new IllegalArgumentException("Tipo de persona no válido: " + request.tipoPersona());
        };
    }

    private PersonaHumana construirPersonaHumana(CrearDonanteDTO request,
                                                  List<Contacto> contactos,
                                                  Direccion direccion,
                                                  Documento documento) {
        return new PersonaHumana(
                contactos,
                direccion,
                documento,
                request.personaHumana().nombre(),
                request.personaHumana().apellido(),
                request.personaHumana().fechaNacimiento(),
                Genero.valueOf(String.valueOf(request.personaHumana().genero()).toUpperCase())
        );
    }

    private PersonaJuridica construirPersonaJuridica(CrearDonanteDTO request,
                                                      List<Contacto> contactos,
                                                      Direccion direccion,
                                                      Documento documento) {
        List<PersonaHumana> representantes = request.personaJuridica().representantes().stream()
                .map(r -> new PersonaHumana(
                        new ArrayList<>(),
                        null,
                        null,
                        r.nombre(),
                        r.apellido(),
                        r.fechaNacimiento(),
                        Genero.valueOf(String.valueOf(r.genero()).toUpperCase())
                ))
                .toList();

        return new PersonaJuridica(
                contactos,
                direccion,
                documento,
                request.personaJuridica().razonSocial(),
                representantes,
                TipoJuridico.valueOf(String.valueOf(request.personaJuridica().tipoJuridico()).toUpperCase()),
                request.personaJuridica().rubro()
        );
    }

    private List<Contacto> construirContactos(List<ContactoDto> contactosDto) {
        return contactosDto.stream()
                .map(c -> new Contacto(
                        TipoContacto.valueOf(String.valueOf(c.tipo()).toUpperCase()),
                        c.detalle(),
                        c.esPredeterminado()
                ))
                .toList();
    }

    private Direccion construirDireccion(DireccionDto dto) {
        return new Direccion(
                dto.calle(),
                dto.numero(),
                dto.ciudad(),
                dto.provincia(),
                dto.pais(),
                dto.departamento(),
                dto.codigoPostal()
        );
    }

    private Documento construirDocumento(DocumentoDto dto) {
        return new Documento(
                TipoDocumento.valueOf(String.valueOf(dto.tipo()).toUpperCase()),
                dto.detalle()
        );
    }

    public Donante buscarPorDocumento(String documento) {
    return donantes.stream()
            .filter(d -> d.getPersona().getDocumento().getDetalle().equalsIgnoreCase(documento))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("No se encontró donante con documento: " + documento));
    }

    public void agregarContacto(int id, Contacto contacto) {
        Donante donante = buscarPorId(id);
        donante.getPersona().agregarContacto(contacto);
    }

    public void eliminarContacto(int id, TipoContacto tipoContacto) {
        Donante donante = buscarPorId(id);
        Contacto contacto = donante.getPersona().getContactos().stream()
                .filter(c -> c.getTipo() == tipoContacto)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No se encontró contacto de tipo: " + tipoContacto));
        donante.getPersona().eliminarContacto(contacto);
    }

    /*public void cambiarContactoPredeterminado(int id, TipoContacto tipoContacto) {
        Donante donante = buscarPorId(id);
        donante.getPersona().getContactos()
                .forEach(c -> c.setEsPredeterminado(c.getTipo() == tipoContacto));
    }*/

    public void actualizarDireccion(int id, Direccion direccion) {
        Donante donante = buscarPorId(id);
        donante.getPersona().setDireccion(direccion);
    }

    public List<Donante> getDonantes() { return donantes; }
    public void setDonantes(List<Donante> donantes) { this.donantes = donantes; }

    public ImportacionDonantesService getImportador() { return importador; }
    public void setImportador(ImportacionDonantesService importador) { this.importador = importador; }
}