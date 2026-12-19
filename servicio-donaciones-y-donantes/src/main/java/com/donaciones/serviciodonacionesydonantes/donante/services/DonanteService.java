package com.donaciones.serviciodonacionesydonantes.donante.services;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.donaciones.dto.OrdenListado;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;
import org.springframework.transaction.annotation.Transactional;

import com.donaciones.serviciodonacionesydonantes.donante.dto.ContactoDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.CrearDonanteDTO;
import com.donaciones.serviciodonacionesydonantes.donante.dto.DireccionDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.DocumentoDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.PersonaDonanteResponseDTO;
import com.donaciones.serviciodonacionesydonantes.donante.dto.PersonaHumanaRequestDTO;
import com.donaciones.serviciodonacionesydonantes.donante.dto.PersonaHumanaResponseDTO;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.donante.repositories.DonanteRepository;
import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.NoEncontradoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;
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
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoPersona;
import com.donaciones.serviciodonacionesydonantes.plugins.notificaciones.NotificacionClient;
import com.donaciones.serviciodonacionesydonantes.plugins.incentivos.ClienteServicioIncentivos;
import com.donaciones.serviciodonacionesydonantes.persona.services.GestorPersonas;

@Service
public class DonanteService {
    private static final Logger log = LoggerFactory.getLogger(DonanteService.class);

    private final DonanteRepository donanteRepository;
    private final ClienteServicioIncentivos clienteServicioIncentivos;
    private final NotificacionClient notificacionClient;
    private final GestorPersonas gestorPersonas;

    public DonanteService(DonanteRepository donanteRepository,
            ClienteServicioIncentivos clienteServicioIncentivos,
            NotificacionClient notificacionClient,
            GestorPersonas gestorPersonas) {
        this.donanteRepository = donanteRepository;
        this.clienteServicioIncentivos = clienteServicioIncentivos;
        this.notificacionClient = notificacionClient;
        this.gestorPersonas = gestorPersonas;
    }

    /** Alta sin usuario (por ejemplo, desde la importación CSV: el usuario se le da después, en segundo plano). */
    public UUID crear(CrearDonanteDTO request) {
        return registrar(request, null, true);
    }

    /**
     * Registra un donante solo si no existe otra persona con el mismo documento. Si viene {@code idUsuario}
     * (registro o alta hecha por el servicio de autenticación), la persona queda vinculada a ese usuario.
     *
     * @return el id del donante creado, o {@code null} cuando el documento ya está registrado.
     */
    /** Si ya hay un donante con el documento de este alta. */
    public boolean existeDocumento(CrearDonanteDTO request) {
        Documento documento = construirDocumento(request.personaGenerica().documento());
        return donanteRepository.existePorDocumento(documento.getTipo(), documento.getDetalle());
    }

    public UUID crear(CrearDonanteDTO request, String idUsuario) {
        return registrar(request, idUsuario, false);
    }

    // masivo: fila de una importación (pueden ser miles), se loguea en DEBUG; el resumen lo deja el importador.
    private UUID registrar(CrearDonanteDTO request, String idUsuario, boolean masivo) {
        Documento documento = construirDocumento(request.personaGenerica().documento());
        if (donanteRepository.existePorDocumento(documento.getTipo(), documento.getDetalle())) {
            return null;
        }
        gestorPersonas.validarUsuarioLibre(idUsuario, null);

        Persona persona = construirPersona(request);
        persona.exigirMail();
        persona.setIdUsuario(idUsuario);
        // Primero se guarda (puede fallar, p. ej. ubicación fuera del catálogo) y recién después se avisa a otros servicios.
        Donante donante = donanteRepository.guardar(new Donante(persona));
        if (masivo) {
            log.debug("Donante registrado por importación: id={}", donante.getId());
        } else {
            log.info("Donante registrado: id={}, conUsuario={}", donante.getId(), idUsuario != null);
        }
        crearPerfilIncentivo(donante);
        enviarBienvenida(persona);
        return donante.getId();
    }

    @Transactional
    public void modificar(UUID id, CrearDonanteDTO request) {
        Donante donante = buscarPorId(id);
        Persona persona = donante.getPersona();

        List<Contacto> contactos = construirContactos(request.personaGenerica().contactos());
        Direccion direccion = construirDireccion(request.personaGenerica().direccion());
        Documento documento = construirDocumento(request.personaGenerica().documento());

        gestorPersonas.alCambiarEmail(persona, persona.emailDeContacto(), primerMail(contactos));
        // Se valida el tipo antes de mutar nada.
        String tipoSolicitado = String.valueOf(request.tipoPersona()).toUpperCase();
        if (persona instanceof PersonaHumana humana && tipoSolicitado.equals("HUMANA")) {
            PersonaHumanaRequestDTO datos = request.personaHumana();
            humana.setNombre(datos.nombre());
            humana.setApellido(datos.apellido());
            humana.setFechaNacimiento(datos.fechaNacimiento());
            humana.setGenero(construirGenero(datos.genero()));
        } else if (persona instanceof PersonaJuridica juridica && tipoSolicitado.equals("JURIDICA")) {
            var datos = request.personaJuridica();
            juridica.setRazonSocial(datos.razonSocial());
            List<PersonaHumana> anteriores = new ArrayList<>(juridica.getRepresentantes());
            List<PersonaHumana> nuevos = construirRepresentantes(datos.representantes(), direccion, anteriores, id);
            // Un representante que se saca deja libre su documento (persona.n_documento es único), para poder
            // cargarlo de nuevo más adelante, acá o en otra jurídica.
            anteriores.stream().filter(anterior -> !nuevos.contains(anterior)).forEach(anterior -> anterior.setDocumento(null));
            juridica.setRepresentantes(nuevos);
            juridica.setTipo(TipoJuridico.valueOf(String.valueOf(datos.tipoJuridico()).toUpperCase()));
            juridica.setRubro(datos.rubro());
        } else {
            throw new SolicitudInvalidaException("No se puede cambiar el tipo de persona de un donante ("
                    + persona.getTipoPersona() + " → " + tipoSolicitado + ")");
        }

        persona.setContactos(contactos);
        persona.exigirMail();
        persona.setDireccion(direccion);
        persona.setDocumento(documento);
        donanteRepository.guardar(donante);
    }

    /** Persiste los cambios de un donante (p. ej. última interacción o el flag de inactividad). */
    public Donante guardar(Donante donante) {
        return donanteRepository.guardar(donante);
    }

    public List<Donante> listar() {
        return donanteRepository.buscarTodos();
    }

    /**
     * Página de donantes. texto busca en nombre, apellido, razón social y documento; tipo es "HUMANA" o
     * "JURIDICA" (como en la API). Ambos opcionales.
     */
    public List<Donante> listarPagina(String texto, String tipo, String estado, OrdenListado orden, int pagina,
            int tamanio) {
        return donanteRepository.buscarPagina(normalizarTexto(texto), tipoPersona(tipo), bajas(estado), orden, pagina,
            tamanio);
    }

    public long contar(String texto, String tipo, String estado) {
        return donanteRepository.contar(normalizarTexto(texto), tipoPersona(tipo), bajas(estado));
    }

    /** estado de la API (activos, bajas o todos) → filtro del repositorio. 400 si no es ninguno. */
    private static Boolean bajas(String estado) {
        if (estado == null || estado.isBlank() || estado.equalsIgnoreCase("activos")) {
            return null;
        }
        if (estado.equalsIgnoreCase("bajas")) {
            return true;
        }
        if (estado.equalsIgnoreCase("todos")) {
            return false;
        }
        throw new SolicitudInvalidaException("estado es activos, bajas o todos.");
    }

    private static String normalizarTexto(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    private static TipoPersona tipoPersona(String tipo) {
        if (tipo == null || tipo.isBlank()) {
            return null;
        }
        return switch (tipo.trim().toUpperCase()) {
            case "HUMANA" -> TipoPersona.FISICA;
            case "JURIDICA" -> TipoPersona.JURIDICA;
            default -> throw new SolicitudInvalidaException("Tipo de persona no válido: " + tipo + " (HUMANA o JURIDICA)");
        };
    }

    /**
     * Baja lógica: el donante deja de listarse y no puede recibir donaciones nuevas; su historial se conserva.
     * También se da de baja su perfil de incentivos (si incentivos falla, la baja igual queda hecha).
     * 404 si no existe; 409 si ya estaba dado de baja.
     */
    public void darDeBaja(UUID id) {
        Donante donante = buscarPorId(id);
        if (donante.estaDadoDeBaja()) {
            throw new ConflictoException("El donante " + id + " ya está dado de baja.");
        }
        // Primero se deshabilita el usuario: si autenticación falla, el donante no queda dado de baja con acceso.
        gestorPersonas.alDarDeBaja(donante.getPersona());
        donante.darDeBaja();
        donanteRepository.guardar(donante);
        log.info("Donante dado de baja: id={}", id);
        try {
            clienteServicioIncentivos.darDeBajaPerfil(id);
        } catch (RuntimeException e) {
            log.warn("No se pudo dar de baja el perfil incentivo del donante {}: {}", id, e.getMessage());
        }
    }

    /**
     * Deshace la baja: el donante vuelve a listarse y a poder donar, su usuario vuelve a estar habilitado y se le
     * crea de nuevo el perfil de incentivos (la baja lo borra). 404 si no existe; 409 si no estaba dado de baja.
     */
    public void reactivar(UUID id) {
        Donante donante = buscarPorId(id);
        if (!donante.estaDadoDeBaja()) {
            throw new ConflictoException("El donante " + id + " no está dado de baja.");
        }
        // Primero el usuario: si autenticación falla, el donante sigue dado de baja.
        gestorPersonas.alReactivar(donante.getPersona());
        donante.reactivar();
        donanteRepository.guardar(donante);
        log.info("Donante reactivado: id={}", id);
        crearPerfilIncentivo(donante);
    }

    public Donante buscarPorId(UUID id) {
        return donanteRepository.buscarPorId(id)
                .orElseThrow(() -> new NoEncontradoException("No se encontró el donante con id: " + id));
    }

    public Donante buscarPorEmail(String email) {
        return donanteRepository.buscarPorEmail(email).orElse(null);
    }

    /** Donantes inactivos hace {@code dias} o más que todavía no fueron notificados. */
    public List<Donante> buscarInactivosSinNotificar(int dias) {
        return donanteRepository.buscarInactivosSinNotificar(dias);
    }

    public PersonaHumanaResponseDTO buscarPersonaHumanaPorDocumento(String documento) {
        return donanteRepository.buscarPersonaHumanaPorNumeroDocumento(documento)
                .map(this::toPersonaHumanaResponseDTO)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró persona humana con documento: " + documento));
    }

    /** Persona del donante (humana o jurídica). La usa servicio-incentivos. */
    public PersonaDonanteResponseDTO buscarPersonaDonante(UUID id) {
        Persona persona = buscarPorId(id).getPersona();
        List<ContactoDto> contactos = persona.getContactos().stream()
                .map(c -> new ContactoDto(c.getTipo().name(), c.getDetalle(), c.esPredeterminado()))
                .toList();

        if (persona instanceof PersonaHumana humana) {
            return new PersonaDonanteResponseDTO(id, "HUMANA", humana.getNombre(), humana.getApellido(), null,
                    toDocumentoDto(humana.getDocumento()), contactos);
        }
        if (persona instanceof PersonaJuridica juridica) {
            return new PersonaDonanteResponseDTO(id, "JURIDICA", null, null, juridica.getRazonSocial(),
                    toDocumentoDto(juridica.getDocumento()), contactos);
        }
        throw new IllegalStateException("Tipo de persona no soportado para el donante: " + id);
    }

    /** Busca un donante humano o un representante de un donante jurídico. */
    public PersonaHumana buscarRepresentantePorDocumento(TipoDocumento tipoDocumento, String numeroDocumento) {
        if (tipoDocumento == null || numeroDocumento == null || numeroDocumento.isBlank()) {
            return null;
        }
        return donanteRepository.buscarPersonaHumana(tipoDocumento, numeroDocumento).orElse(null);
    }

    /**
     * Agrega un contacto si no existe otro con los mismos datos.
     *
     * @return {@code false} si el contacto ya estaba registrado.
     */
    @Transactional
    public boolean agregarContacto(UUID id, Contacto contacto) {
        Donante donante = buscarPorId(id);
        boolean contactoExistente = donante.getPersona().getContactos().stream()
                .anyMatch(actual -> actual.getTipo() == contacto.getTipo()
                        && java.util.Objects.equals(actual.getDetalle(), contacto.getDetalle())
                        && actual.esPredeterminado() == contacto.esPredeterminado());
        if (contactoExistente) {
            return false;
        }
        Persona persona = donante.getPersona();
        String emailAnterior = persona.emailDeContacto();
        persona.agregarContacto(contacto);
        gestorPersonas.alCambiarEmail(persona, emailAnterior, persona.emailDeContacto());
        donanteRepository.guardar(donante);
        return true;
    }

    @Transactional
    public void eliminarContacto(UUID id, TipoContacto tipoContacto) {
        Donante donante = buscarPorId(id);
        Contacto contacto = buscarContacto(donante, tipoContacto);
        Persona persona = donante.getPersona();
        String emailAnterior = persona.emailDeContacto();
        persona.eliminarContacto(contacto);
        persona.exigirMail();
        gestorPersonas.alCambiarEmail(persona, emailAnterior, persona.emailDeContacto());
        donanteRepository.guardar(donante);
    }

    private static String primerMail(List<Contacto> contactos) {
        return contactos.stream()
                .filter(c -> c.getTipo() == TipoContacto.MAIL)
                .map(Contacto::getDetalle)
                .findFirst()
                .orElse(null);
    }

    @Transactional
    public void cambiarContactoPredeterminado(UUID id, TipoContacto tipoContacto) {
        Donante donante = buscarPorId(id);
        Contacto contacto = buscarContacto(donante, tipoContacto);
        donante.getPersona().cambiarContactoPredeterminado(tipoContacto, contacto.getDetalle());
        donanteRepository.guardar(donante);
    }

    @Transactional
    public void actualizarDireccion(UUID id, Direccion direccion) {
        Donante donante = buscarPorId(id);
        donante.getPersona().setDireccion(direccion);
        donanteRepository.guardar(donante);
    }

    private Contacto buscarContacto(Donante donante, TipoContacto tipoContacto) {
        return donante.getPersona().getContactos().stream()
                .filter(c -> c.getTipo() == tipoContacto)
                .findFirst()
                .orElseThrow(() -> new NoEncontradoException("No se encontró contacto de tipo: " + tipoContacto));
    }

    private void crearPerfilIncentivo(Donante donante) {
        if (donante == null || donante.getId() == null) {
            return;
        }

        // El donante ya quedó guardado: si incentivos falla no se corta el alta.
        try {
            clienteServicioIncentivos.crearPerfilIncentivo(donante.getId());
        } catch (RuntimeException e) {
            log.warn("No se pudo crear el perfil incentivo del donante {}: {}", donante.getId(), e.getMessage());
        }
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
                construirGenero(request.personaHumana().genero()));
    }

    private PersonaJuridica construirPersonaJuridica(CrearDonanteDTO request,
            List<Contacto> contactos,
            Direccion direccion,
            Documento documento) {
        return new PersonaJuridica(
                contactos,
                direccion,
                documento,
                request.personaJuridica().razonSocial(),
                construirRepresentantes(request.personaJuridica().representantes(), direccion, List.of(), null),
                TipoJuridico.valueOf(String.valueOf(request.personaJuridica().tipoJuridico()).toUpperCase()),
                request.personaJuridica().rubro());
    }

    /**
     * Representantes de una jurídica: nombre, apellido, documento, correo, fecha de nacimiento y género (todo opcional
     * salvo el nombre). Cada uno usa su dirección si la trae; si no, la de la jurídica (persona.id_direccion es
     * obligatoria). Al editar, un representante con el mismo documento que uno de {@code actuales} se actualiza en lugar
     * de crearse de nuevo (persona.n_documento es único). 409 si el documento ya es de otro donante o de un
     * representante de otra jurídica; 400 si dos representantes traen el mismo documento.
     */
    private List<PersonaHumana> construirRepresentantes(List<PersonaHumanaRequestDTO> representantes,
            Direccion direccionJuridica, List<PersonaHumana> actuales, UUID idDonante) {
        List<PersonaHumana> resultado = new ArrayList<>();
        if (representantes == null) {
            return resultado;
        }
        java.util.Set<String> documentos = new java.util.HashSet<>();
        for (PersonaHumanaRequestDTO r : representantes) {
            Documento documento = documentoRepresentante(r.documento());
            if (documento != null) {
                if (!documentos.add(documento.getTipo() + " " + documento.getDetalle().toLowerCase())) {
                    throw new SolicitudInvalidaException(
                            "Hay dos representantes con el documento " + documento.getDetalle() + ".");
                }
                donanteRepository.buscarPorDocumento(documento.getTipo(), documento.getDetalle())
                        .filter(otro -> !otro.getId().equals(idDonante))
                        .ifPresent(otro -> {
                            throw new ConflictoException("Ya hay una persona registrada con el documento "
                                    + documento.getDetalle() + ": no puede ser representante.");
                        });
            }
            Direccion direccion = r.direccion() != null ? construirDireccion(r.direccion()) : direccionJuridica;
            List<Contacto> contactos = new ArrayList<>();
            if (r.correo() != null && !r.correo().isBlank()) {
                contactos.add(new Contacto(TipoContacto.MAIL, r.correo().trim(), true));
            }
            PersonaHumana existente = documento == null ? null : actuales.stream()
                    .filter(actual -> mismoDocumento(actual.getDocumento(), documento))
                    .findFirst().orElse(null);
            if (existente == null) {
                resultado.add(new PersonaHumana(contactos, direccion, documento, r.nombre(), r.apellido(),
                        r.fechaNacimiento(), construirGenero(r.genero())));
            } else {
                existente.setNombre(r.nombre());
                existente.setApellido(r.apellido());
                existente.setFechaNacimiento(r.fechaNacimiento());
                existente.setGenero(construirGenero(r.genero()));
                existente.setContactos(contactos);
                existente.setDireccion(direccion);
                resultado.add(existente);
            }
        }
        return resultado;
    }

    /** Documento de un representante, o null si no lo trae. Sin tipo, se toma DNI. */
    private Documento documentoRepresentante(DocumentoDto dto) {
        if (dto == null || dto.detalle() == null || dto.detalle().isBlank()) {
            return null;
        }
        String tipo = dto.tipo() == null || dto.tipo().isBlank() ? "DNI" : dto.tipo();
        return new Documento(TipoDocumento.valueOf(tipo.toUpperCase()), dto.detalle().trim());
    }

    private static boolean mismoDocumento(Documento a, Documento b) {
        return a != null && b != null && a.getTipo() == b.getTipo() && a.getDetalle() != null
                && a.getDetalle().equalsIgnoreCase(b.getDetalle());
    }

    /** El género es opcional (el front no lo pide para los representantes de una jurídica): null queda null. */
    private Genero construirGenero(Genero genero) {
        return genero;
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
}
