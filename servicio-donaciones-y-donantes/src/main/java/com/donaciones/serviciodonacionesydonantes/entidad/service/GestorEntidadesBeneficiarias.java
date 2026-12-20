package com.donaciones.serviciodonacionesydonantes.entidad.service;

import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.donaciones.dto.OrdenListado;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.donante.dto.ContactoDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.DireccionDto;
import com.donaciones.serviciodonacionesydonantes.entidad.dto.EntidadBeneficiariaDto;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.persona.models.Contacto;
import com.donaciones.serviciodonacionesydonantes.persona.models.Direccion;
import com.donaciones.serviciodonacionesydonantes.persona.models.Documento;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoContacto;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;
import com.donaciones.serviciodonacionesydonantes.entidad.repositories.EntidadBeneficiariaRepository;
import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.NoEncontradoException;
import com.donaciones.serviciodonacionesydonantes.necesidad.repositories.NecesidadRepository;
import com.donaciones.serviciodonacionesydonantes.persona.services.GestorPersonas;

@Service
public class GestorEntidadesBeneficiarias {
    private static final Logger log = LoggerFactory.getLogger(GestorEntidadesBeneficiarias.class);

    private final EntidadBeneficiariaRepository entidadRepository;
    // Las necesidades no son una columna de la entidad: viven en su tabla y se cargan en cada lectura.
    private final NecesidadRepository necesidadRepository;
    private final GestorPersonas gestorPersonas;

    public GestorEntidadesBeneficiarias(
        EntidadBeneficiariaRepository entidadRepository,
        NecesidadRepository necesidadRepository,
        GestorPersonas gestorPersonas
    ) {
        this.entidadRepository = entidadRepository;
        this.necesidadRepository = necesidadRepository;
        this.gestorPersonas = gestorPersonas;
    }

    /** Entidades activas (sin las dadas de baja), con sus necesidades. Es lo que usan los algoritmos de asignación. */
    public List<EntidadBeneficiaria> getEntidadesBeneficiarias() {
        return entidadRepository.buscarTodas().stream().filter(entidad -> !entidad.estaDadaDeBaja()).map(this::conNecesidades).toList();
    }

    /** Página de entidades sin cargar sus necesidades. texto busca en razón social, rubro y ciudad (opcional). */
    public List<EntidadBeneficiaria> buscarPagina(String texto, Boolean bajas, OrdenListado orden, int pagina, int tamanio) {
        return entidadRepository.buscarPagina(normalizar(texto), bajas, orden, pagina, tamanio);
    }

    public long contar(String texto, Boolean bajas) {
        return entidadRepository.contar(normalizar(texto), bajas);
    }

    private static String normalizar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    /** Da de alta la entidad y le asigna su id. El CUIT no puede repetirse. */
    public synchronized EntidadBeneficiaria crear(EntidadBeneficiaria entidad) {
        validarDocumentoDisponible(cuitDe(entidad), null);
        entidad.getPersonaJuridica().exigirMail();
        gestorPersonas.validarUsuarioLibre(entidad.getPersonaJuridica().getIdUsuario(), null);

        entidad.setId(UUID.randomUUID());
        EntidadBeneficiaria creada = conNecesidades(entidadRepository.guardar(entidad));
        log.info("Entidad beneficiaria registrada: id={}, conUsuario={}", entidad.getId(),
            entidad.getPersonaJuridica().getIdUsuario() != null);
        return creada;
    }

    /** Persiste los cambios de una entidad ya existente (por ejemplo, tras modificar su persona jurídica). */
    public EntidadBeneficiaria guardar(EntidadBeneficiaria entidad) {
        return conNecesidades(entidadRepository.guardar(entidad));
    }

    public EntidadBeneficiaria obtenerPorId(UUID id) {
        return entidadRepository.buscarPorId(id)
            .map(this::conNecesidades)
            .orElseThrow(() -> new NoEncontradoException("No existe la entidad beneficiaria con id " + id));
    }

    /** Falla con 409 si otra entidad (distinta de {@code idExcluido}, si se informa) ya usa ese CUIT. */
    public void validarDocumentoDisponible(String documento, UUID idExcluido) {
        if (entidadRepository.existePorCuit(documento, idExcluido)) {
            throw new ConflictoException("Ya existe una entidad beneficiaria con el documento " + documento);
        }
    }

    /**
     * Baja lógica: deja de listarse y sus necesidades no participan de la asignación (lo ya asignado sigue su
     * curso). Se conserva todo su historial. 404 si no existe; 409 si ya estaba dada de baja.
     */
    public void darDeBaja(UUID id) {
        EntidadBeneficiaria entidad = obtenerPorId(id);
        if (entidad.estaDadaDeBaja()) {
            throw new ConflictoException("La entidad beneficiaria " + id + " ya está dada de baja.");
        }
        // Primero se deshabilita el usuario: si autenticación falla, la entidad no queda dada de baja con acceso.
        gestorPersonas.alDarDeBaja(entidad.getPersonaJuridica());
        entidad.darDeBaja();
        entidadRepository.guardar(entidad);
        log.info("Entidad beneficiaria dada de baja: id={}", id);
    }

    /**
     * Deshace la baja: la entidad vuelve a listarse, sus necesidades vuelven a participar de la asignación y su
     * usuario vuelve a estar habilitado. 404 si no existe; 409 si no estaba dada de baja.
     */
    public void reactivar(UUID id) {
        EntidadBeneficiaria entidad = obtenerPorId(id);
        if (!entidad.estaDadaDeBaja()) {
            throw new ConflictoException("La entidad beneficiaria " + id + " no está dada de baja.");
        }
        // Primero el usuario: si autenticación falla, la entidad sigue dada de baja.
        gestorPersonas.alReactivar(entidad.getPersonaJuridica());
        entidad.reactivar();
        entidadRepository.guardar(entidad);
        log.info("Entidad beneficiaria reactivada: id={}", id);
    }

    public List<EntidadBeneficiaria> obtenerConNecesidadesInsatisfechas() {
        List<EntidadBeneficiaria> entidadesConNecesidadesInsatisfechas = new ArrayList<>();

        for (EntidadBeneficiaria entidad : getEntidadesBeneficiarias()) {
            if (!entidad.obtenerNecesidadesInsatisfechas().isEmpty()) {
                entidadesConNecesidadesInsatisfechas.add(entidad);
            }
        }

        return entidadesConNecesidadesInsatisfechas;
    }


    private EntidadBeneficiaria conNecesidades(EntidadBeneficiaria entidad) {
        // Lista propia y modificable: entidad.agregarNecesidad(...) la sigue usando.
        entidad.setNecesidades(new ArrayList<>(necesidadRepository.buscarPorEntidad(entidad.getId())));
        return entidad;
    }

    private String cuitDe(EntidadBeneficiaria entidad) {
        return entidad.getPersonaJuridica().getDocumento().getDetalle();
    }

    /**
     * Reemplaza los contactos de la entidad por los de la edición. El MAIL es el email de ingreso: si cambió, se
     * cambia primero en autenticación (si falla, los contactos quedan como estaban). Sin contactos no se toca nada.
     */
    public void cambiarContactos(PersonaJuridica persona, List<ContactoDto> contactosDto) {
        if (contactosDto == null) {
            return;
        }
        List<Contacto> contactos = contactos(contactosDto);
        String emailNuevo = contactos.stream()
            .filter(c -> c.getTipo() == TipoContacto.MAIL)
            .map(Contacto::getDetalle)
            .findFirst().orElse(null);
        gestorPersonas.alCambiarEmail(persona, persona.emailDeContacto(), emailNuevo);
        persona.setContactos(contactos);
    }

    private static List<Contacto> contactos(List<ContactoDto> contactosDto) {
        return new ArrayList<>(contactosDto.stream()
            .map(c -> new Contacto(TipoContacto.valueOf(c.tipo()), c.detalle(), c.esPredeterminado()))
            .toList());
    }

    /** Arma la entidad (todavía sin guardar ni usuario) con los datos del alta. */
    public EntidadBeneficiaria desde(EntidadBeneficiariaDto dto) {
        List<Contacto> contactos = dto.contactos() == null ? List.of() : contactos(dto.contactos());
        DireccionDto d = dto.direccion();
        Direccion direccion = d == null
            ? new Direccion(null, 0, null, null, null, null, null)
            : new Direccion(d.calle(), d.numero() == null ? 0 : d.numero(), d.ciudad(), d.provincia(), d.pais(),
                d.departamento(), d.codigoPostal());
        Documento documento = new Documento(TipoDocumento.valueOf(dto.documento().tipo()), dto.documento().detalle());
        PersonaJuridica personaJuridica = new PersonaJuridica(contactos, direccion, documento,
            dto.razonSocial(), new ArrayList<>(), dto.tipoJuridico(), dto.rubro());
        return new EntidadBeneficiaria(personaJuridica, null);
    }

    /** CUIT del alta, para validar antes de crear el usuario. */
    public boolean existeCuit(String cuit) {
        try {
            validarDocumentoDisponible(cuit, null);
            return false;
        } catch (ConflictoException e) {
            return true;
        }
    }
}
