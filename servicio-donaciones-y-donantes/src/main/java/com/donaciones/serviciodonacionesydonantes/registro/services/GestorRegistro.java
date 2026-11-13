package com.donaciones.serviciodonacionesydonantes.registro.services;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.autorizacion.models.Rol;
import com.donaciones.serviciodonacionesydonantes.donante.dto.ContactoDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.CrearDonanteDTO;
import com.donaciones.serviciodonacionesydonantes.donante.services.DonanteService;
import com.donaciones.serviciodonacionesydonantes.entidad.dto.EntidadBeneficiariaDto;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.entidad.service.GestorEntidadesBeneficiarias;
import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;
import com.donaciones.serviciodonacionesydonantes.persona.services.GestorPersonas;
import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.ClienteAutenticacion;

/**
 * Alta de donantes y entidades beneficiarias CON usuario para ingresar. Este servicio es el dueño de las personas: crea
 * la persona y le pide el usuario al servicio de autenticación (que solo se ocupa de la identidad).
 * <ul>
 *   <li>Con contraseña: la persona se registra sola (R3).</li>
 *   <li>Sin contraseña (null): la da de alta una persona administradora; autenticación genera una temporal y se la
 *       manda por mail (R15).</li>
 * </ul>
 * Todo lo que se puede validar se valida antes de crear el usuario. Si después falla el alta de la persona, se borra el
 * usuario: no quedan usuarios sin persona.
 */
@Service
public class GestorRegistro {

    private final ClienteAutenticacion autenticacion;
    private final DonanteService donanteService;
    private final GestorEntidadesBeneficiarias gestorEntidades;
    private final GestorPersonas gestorPersonas;

    public GestorRegistro(ClienteAutenticacion autenticacion, DonanteService donanteService,
            GestorEntidadesBeneficiarias gestorEntidades, GestorPersonas gestorPersonas) {
        this.autenticacion = autenticacion;
        this.donanteService = donanteService;
        this.gestorEntidades = gestorEntidades;
        this.gestorPersonas = gestorPersonas;
    }

    /** Devuelve el id del donante creado. */
    public UUID registrarDonante(CrearDonanteDTO datos, String contrasena) {
        if (datos == null || datos.personaGenerica() == null || datos.personaGenerica().documento() == null) {
            throw new SolicitudInvalidaException("Faltan los datos del donante.");
        }
        String email = emailDe(datos.personaGenerica().contactos());
        validarEmailLibre(email);
        if (donanteService.existeDocumento(datos)) {
            throw new ConflictoException("Ya hay un donante registrado con ese documento.");
        }
        boolean juridica = "JURIDICA".equalsIgnoreCase(datos.tipoPersona());
        String nombre = juridica
            ? (datos.personaJuridica() == null ? null : datos.personaJuridica().razonSocial())
            : (datos.personaHumana() == null ? null : datos.personaHumana().nombre());
        String apellido = juridica || datos.personaHumana() == null ? null : datos.personaHumana().apellido();

        String idUsuario = autenticacion.crearUsuario(email, nombre, apellido, Rol.DONANTE, contrasena);
        try {
            UUID id = donanteService.crear(datos, idUsuario);
            if (id == null) {
                throw new ConflictoException("Ya hay un donante registrado con ese documento.");
            }
            return id;
        } catch (RuntimeException e) {
            autenticacion.eliminarUsuarioSinFallar(idUsuario);
            throw e;
        }
    }

    /** Devuelve la entidad creada. */
    public EntidadBeneficiaria registrarEntidad(EntidadBeneficiariaDto datos, String contrasena) {
        if (datos == null || datos.documento() == null) {
            throw new SolicitudInvalidaException("Faltan los datos de la entidad.");
        }
        String email = emailDe(datos.contactos());
        validarEmailLibre(email);
        if (gestorEntidades.existeCuit(datos.documento().detalle())) {
            throw new ConflictoException("Ya hay una entidad registrada con ese CUIT.");
        }
        EntidadBeneficiaria entidad = gestorEntidades.desde(datos);

        String idUsuario = autenticacion.crearUsuario(email, datos.razonSocial(), null, Rol.ENTIDAD_BENEFICIARIA, contrasena);
        try {
            entidad.getPersonaJuridica().setIdUsuario(idUsuario);
            return gestorEntidades.crear(entidad);
        } catch (RuntimeException e) {
            autenticacion.eliminarUsuarioSinFallar(idUsuario);
            throw e;
        }
    }

    /**
     * Una persona ya cargada (por un admin o por CSV) no se puede "reclamar" registrándose con su email: cualquiera que
     * lo conociera se quedaría con la cuenta. Para darle acceso, que use "olvidé mi contraseña" o lo haga un admin.
     */
    private void validarEmailLibre(String email) {
        if (gestorPersonas.existeConEmail(email)) {
            throw new ConflictoException("Ya hay una persona registrada con el email " + email
                + ". Si es tuya, usá \"olvidé mi contraseña\" o pedile a una persona administradora que te dé acceso.");
        }
    }

    /** El contacto MAIL es obligatorio: es el email de ingreso. */
    private static String emailDe(List<ContactoDto> contactos) {
        if (contactos != null) {
            for (ContactoDto contacto : contactos) {
                if ("MAIL".equalsIgnoreCase(contacto.tipo()) && contacto.detalle() != null && !contacto.detalle().isBlank()) {
                    return contacto.detalle().trim();
                }
            }
        }
        throw new SolicitudInvalidaException("La persona tiene que tener un contacto MAIL: es su email de ingreso.");
    }
}
