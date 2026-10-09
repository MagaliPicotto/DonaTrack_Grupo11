package com.donaciones.serviciodonacionesydonantes.donante.services;

import java.util.ArrayList;
import java.util.List;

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
public class DonanteService {
    private List<Donante> donantes;
    private int ultimoId;

    private final ClienteServicioIncentivos clienteServicioIncentivos;
    private final NotificacionClient notificacionClient;

    public DonanteService(ClienteServicioIncentivos clienteServicioIncentivos, NotificacionClient notificacionClient) {
        this.donantes = new ArrayList<>();
        this.ultimoId = 0;
        this.clienteServicioIncentivos = clienteServicioIncentivos;
        this.notificacionClient = notificacionClient;
    }

    /**
     * Registra un donante solo si no existe otra persona con el mismo documento.
     *
     * @return el id del donante creado, o {@code null} cuando el documento ya está registrado.
     */
    public Integer crear(CrearDonanteDTO request) {
        Documento documento = construirDocumento(request.personaGenerica().documento());
        if (existeDocumento(documento.getTipo(), documento.getDetalle())) {
            return null;
        }

        Persona persona = construirPersona(request);
        crearPerfilIncentivo(persona);
        int id = registrar(persona);
        enviarBienvenida(persona);
        return id;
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

    public PersonaHumanaResponseDTO buscarPersonaHumanaPorDocumento(String documento) {
        return donantes.stream()
                .map(d -> buscarPersonaHumanaPorDocumentoEnPersona(d.getPersona(), documento))
                .filter(java.util.Objects::nonNull)
                .findFirst()
                .map(this::toPersonaHumanaResponseDTO)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró persona humana con documento: " + documento));
    }

    /** Busca un donante humano o un representante de un donante jurídico. */
    public PersonaHumana buscarRepresentantePorDocumento(TipoDocumento tipoDocumento, String numeroDocumento) {
        if (tipoDocumento == null || numeroDocumento == null || numeroDocumento.isBlank()) {
            return null;
        }

        return donantes.stream()
                .map(d -> buscarPersonaHumanaPorDocumentoEnPersona(
                        d.getPersona(), tipoDocumento, numeroDocumento))
                .filter(java.util.Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    /**
     * Agrega un contacto si no existe otro con los mismos datos.
     *
     * @return {@code false} si el contacto ya estaba registrado.
     */
    public boolean agregarContacto(int id, Contacto contacto) {
        Donante donante = buscarPorId(id);
        boolean contactoExistente = donante.getPersona().getContactos().stream()
                .anyMatch(actual -> actual.getTipo() == contacto.getTipo()
                        && java.util.Objects.equals(actual.getDetalle(), contacto.getDetalle())
                        && actual.esPredeterminado() == contacto.esPredeterminado());
        if (contactoExistente) {
            return false;
        }
        donante.getPersona().agregarContacto(contacto);
        return true;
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

    public void setDonantes(List<Donante> donantes) {
        this.donantes = donantes;
    }

    public List<Donante> obtenerDonantes() {
        return this.donantes;
    }

    private int registrar(Persona persona) {
        this.ultimoId++;
        Donante donante = new Donante(persona, new ArrayList<>(), this.ultimoId);
        this.donantes.add(donante);
        return this.ultimoId;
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

    private void enviarBienvenida(Persona persona) {
        Contacto contactoMail = persona.getContactos().stream()
                .filter(c -> c.getTipo() == TipoContacto.MAIL)
                .findFirst()
                .orElse(null);

        if (contactoMail == null) {
            return;
        }

        String nombre = obtenerNombreParaSaludo(persona);
        String mensaje = "¡Hola" + (nombre != null ? " " + nombre : "") + "! Te damos la bienvenida a DonaTrack. "
                + "Gracias por sumarte como donante, tu ayuda hace la diferencia.";

        try {
            notificacionClient.enviarNotificacion(contactoMail, mensaje);
        } catch (RuntimeException e) {
            System.err.println("Error al enviar el mail de bienvenida: " + e.getMessage());
        }
    }

    private String obtenerNombreParaSaludo(Persona persona) {
        if (persona instanceof PersonaHumana humana) {
            return humana.getNombre();
        }
        if (persona instanceof PersonaJuridica juridica) {
            return juridica.getRazonSocial();
        }
        return null;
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
        return new ArrayList<>(contactosDto.stream()
                .map(c -> new Contacto(
                        TipoContacto.valueOf(String.valueOf(c.tipo()).toUpperCase()),
                        c.detalle(),
                        c.esPredeterminado()))
                .toList());
    }

    private Direccion construirDireccion(DireccionDto dto) {
        return new Direccion(
                dto.calle(),
                dto.numero() == null ? 0 : dto.numero(),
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

    private PersonaHumana buscarPersonaHumanaPorDocumentoEnPersona(Persona persona, String documento) {
        if (persona instanceof PersonaHumana humana && documentoCoincide(humana.getDocumento(), documento)) {
            return humana;
        }

        if (persona instanceof PersonaJuridica juridica) {
            return juridica.getRepresentantes().stream()
                    .filter(r -> documentoCoincide(r.getDocumento(), documento))
                    .findFirst()
                    .orElse(null);
        }

        return null;
    }

    private PersonaHumana buscarPersonaHumanaPorDocumentoEnPersona(
            Persona persona, TipoDocumento tipoDocumento, String numeroDocumento) {
        if (persona instanceof PersonaHumana humana
                && documentoCoincide(humana.getDocumento(), tipoDocumento, numeroDocumento)) {
            return humana;
        }

        if (persona instanceof PersonaJuridica juridica) {
            return juridica.getRepresentantes().stream()
                    .filter(r -> documentoCoincide(r.getDocumento(), tipoDocumento, numeroDocumento))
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

    private boolean documentoCoincide(Documento documento, String valor) {
        return documento != null
                && documento.getDetalle() != null
                && documento.getDetalle().equalsIgnoreCase(valor);
    }

    private boolean documentoCoincide(Documento documento, TipoDocumento tipo, String valor) {
        return documento != null
                && documento.getTipo() == tipo
                && documentoCoincide(documento, valor);
    }

    private boolean existeDocumento(TipoDocumento tipoDocumento, String numeroDocumento) {
        return donantes.stream()
                .map(Donante::getPersona)
                .anyMatch(persona -> personaTieneDocumento(persona, tipoDocumento, numeroDocumento));
    }

    private boolean personaTieneDocumento(Persona persona, TipoDocumento tipoDocumento, String numeroDocumento) {
        if (documentoCoincide(persona.getDocumento(), tipoDocumento, numeroDocumento)) {
            return true;
        }

        return persona instanceof PersonaJuridica juridica
                && juridica.getRepresentantes().stream()
                        .anyMatch(representante -> documentoCoincide(
                                representante.getDocumento(), tipoDocumento, numeroDocumento));
    }
}
