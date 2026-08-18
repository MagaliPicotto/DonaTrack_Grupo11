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
import com.donaciones.serviciodonacionesydonantes.donante.dto.PersonaHumanaResponseDTO;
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
import com.donaciones.serviciodonacionesydonantes.plugins.incentivos.ClienteServicioIncentivos;

@Service
public class GestorDonantes {
    private List<Donante> donantes;
    private int ultimoId;

    @Value("${app.inactividad.dias}")
    private int diasInactividad;

    private final NotificacionClient notificacionClient;
    private final ClienteServicioIncentivos clienteServicioIncentivos;

    public GestorDonantes(
            NotificacionClient notificacionClient,
            ClienteServicioIncentivos clienteServicioIncentivos) {
        this.donantes = new ArrayList<>();
        this.ultimoId = 0;
        this.notificacionClient = notificacionClient;
        this.clienteServicioIncentivos = clienteServicioIncentivos;
    }

    public void crear(CrearDonanteDTO request) {
        Persona persona = construirPersona(request);
        crearPerfilIncentivo(persona);
        registrar(persona);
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

    public PersonaHumanaResponseDTO buscarPersonaHumanaPorDocumento(TipoDocumento tipoDocumento, String documento) {
        return donantes.stream()
                .map(d -> buscarPersonaHumanaPorDocumentoEnPersona(d.getPersona(), tipoDocumento, documento))
                .filter(java.util.Objects::nonNull)
                .findFirst()
                .map(this::toPersonaHumanaResponseDTO)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontro persona humana con tipo de documento " + tipoDocumento + " y documento: " + documento));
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

    public void cambiarContactoPredeterminado(int id, TipoContacto tipoContacto) {
        Donante donante = buscarPorId(id);
        Contacto contacto = donante.getPersona().getContactos().stream()
                .filter(c -> c.getTipo() == tipoContacto)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No se encontró contacto de tipo: " + tipoContacto));
        donante.getPersona().cambiarContactoPredeterminado(tipoContacto, contacto.getDetalle());
    }

    public void actualizarDireccion(int id, Direccion direccion) {
        Donante donante = buscarPorId(id);
        donante.getPersona().setDireccion(direccion);
    }

    public Contacto obtenerContactoPredeterminado(int id) {
        Donante donante = buscarPorId(id);
        Contacto contacto = donante.getPersona().obtenerContactoPredeterminado();
        if (contacto == null) {
            throw new IllegalArgumentException("El donante no tiene contacto predeterminado");
        }
        return contacto;
    }

    @Scheduled(cron = "${app.inactividad.cron}")
    public void notificarDonanteInactivo() {
        for (Donante donante : donantes) {
            if (!donante.estaInactivoHace(diasInactividad)
                    || donante.isNotificadoInactividad()) {
                continue;
            }

            try {
                Contacto contacto = donante.getPersona().obtenerContactoPredeterminado();
                String mensaje = "Hace más de " + diasInactividad
                        + " días que no interactuás con la plataforma. ¡Tu ayuda puede hacer la diferencia!";

                notificacionClient.enviarNotificacion(contacto, mensaje);
                donante.setNotificadoInactividad(true);
            } catch (RuntimeException e) {
                System.err.println("Error al notificar inactividad del donante " + donante.getId() + ": " + e.getMessage());
            }
        }
    }

    public void setDonantes(List<Donante> donantes) {
        this.donantes = donantes;
    }

    private void registrar(Persona persona) {
        this.ultimoId++;
        Donante donante = new Donante(persona, new ArrayList<>(), this.ultimoId);
        this.donantes.add(donante);
    }

    private void crearPerfilIncentivo(Persona persona) {
        if (persona == null || persona.getDocumento() == null || persona.getDocumento().getTipo() == null
                || persona.getDocumento().getDetalle() == null || persona.getDocumento().getDetalle().isBlank()) {
            return;
        }

        clienteServicioIncentivos.crearPerfilIncentivo(
                persona.getDocumento().getTipo(),
                persona.getDocumento().getDetalle());
    }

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
                Genero.valueOf(String.valueOf(request.personaHumana().genero()).toUpperCase()));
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
                        Genero.valueOf(String.valueOf(r.genero()).toUpperCase())))
                .toList();

        return new PersonaJuridica(
                contactos,
                direccion,
                documento,
                request.personaJuridica().razonSocial(),
                representantes,
                TipoJuridico.valueOf(String.valueOf(request.personaJuridica().tipoJuridico()).toUpperCase()),
                request.personaJuridica().rubro());
    }

    private List<Contacto> construirContactos(List<ContactoDto> contactosDto) {
        return contactosDto.stream()
                .map(c -> new Contacto(
                        TipoContacto.valueOf(String.valueOf(c.tipo()).toUpperCase()),
                        c.detalle(),
                        c.esPredeterminado()))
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
                dto.codigoPostal());
    }

    private Documento construirDocumento(DocumentoDto dto) {
        return new Documento(
                TipoDocumento.valueOf(String.valueOf(dto.tipo()).toUpperCase()),
                dto.detalle());
    }

    private PersonaHumana buscarPersonaHumanaPorDocumentoEnPersona(Persona persona, TipoDocumento tipoDocumento, String documento) {
        if (persona instanceof PersonaHumana humana && documentoCoincide(humana.getDocumento(), tipoDocumento, documento)) {
            return humana;
        }

        if (persona instanceof PersonaJuridica juridica) {
            return juridica.getRepresentantes().stream()
                    .filter(r -> documentoCoincide(r.getDocumento(), tipoDocumento, documento))
                    .findFirst()
                    .orElse(null);
        }

        return null;
    }

    private PersonaHumanaResponseDTO toPersonaHumanaResponseDTO(PersonaHumana humana) {
        return new PersonaHumanaResponseDTO(
                humana.getContactos().stream()
                        .map(c -> new ContactoDto(
                                c.getTipo().name(),
                                c.getDetalle(),
                                c.esPredeterminado()))
                        .toList(),
                toDireccionDto(humana.getDireccion()),
                toDocumentoDto(humana.getDocumento()),
                humana.getNombre(),
                humana.getApellido(),
                humana.getFechaNacimiento(),
                humana.getGenero());
    }

    private DireccionDto toDireccionDto(Direccion direccion) {
        if (direccion == null) {
            return null;
        }
        return new DireccionDto(
                direccion.getCalle(),
                direccion.getNumero(),
                direccion.getCiudad(),
                direccion.getProvincia(),
                direccion.getPais(),
                direccion.getDepartamento(),
                direccion.getCodigoPostal());
    }

    private DocumentoDto toDocumentoDto(Documento documento) {
        if (documento == null) {
            return null;
        }
        return new DocumentoDto(documento.getTipo().name(), documento.getDetalle());
    }

    private boolean documentoCoincide(Documento documento, TipoDocumento tipoDocumento, String valor) {
        return documento != null
                && documento.getTipo() == tipoDocumento
                && documento.getDetalle() != null
                && documento.getDetalle().equalsIgnoreCase(valor);
    }
}
