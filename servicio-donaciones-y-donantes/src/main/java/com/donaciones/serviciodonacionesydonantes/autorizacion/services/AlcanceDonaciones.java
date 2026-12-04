package com.donaciones.serviciodonacionesydonantes.autorizacion.services;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.autorizacion.models.Rol;
import com.donaciones.serviciodonacionesydonantes.autorizacion.models.UsuarioLogueado;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.TipoEstadoDonacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.repositories.FiltroDonaciones;
import com.donaciones.serviciodonacionesydonantes.persona.services.GestorPersonas;

/**
 * Qué donaciones puede ver quien pide en las búsquedas abiertas (GET /donaciones-independientes y GraphQL):
 * <ul>
 *   <li>ADMIN y SERVICIO: todas, con el nombre del donante.</li>
 *   <li>Un donante que filtra por su idDonante, o una entidad que filtra por su idEntidad: las suyas en cualquier
 *       estado, con el nombre del donante.</li>
 *   <li>El resto (anónimo incluido): solo las ENTREGADO y sin el nombre del donante (landing y mapa).</li>
 * </ul>
 */
@Service
public class AlcanceDonaciones {

    private final GestorUsuarioActual usuarioActual;
    private final GestorPersonas personas;

    public AlcanceDonaciones(GestorUsuarioActual usuarioActual, GestorPersonas personas) {
        this.usuarioActual = usuarioActual;
        this.personas = personas;
    }

    /** Alcance de quien hace el pedido en curso. Solo consulta la persona si es donante o entidad. */
    public Alcance actual() {
        UsuarioLogueado usuario = usuarioActual.obtener();
        if (usuario == null) {
            return Alcance.PUBLICO;
        }
        if (usuario.getRol() == Rol.ADMIN || usuario.getRol() == Rol.SERVICIO) {
            return Alcance.TOTAL;
        }
        if ((usuario.getRol() == Rol.DONANTE || usuario.getRol() == Rol.ENTIDAD_BENEFICIARIA)
                && usuario.getIdUsuario() != null) {
            return personas.porUsuario(usuario.getIdUsuario())
                .map(persona -> new Alcance(false, persona.idDonante(), persona.idEntidad()))
                .orElse(Alcance.PUBLICO);
        }
        return Alcance.PUBLICO;
    }

    /**
     * total: ve todo. idDonante / idEntidad: el donante o la entidad que es quien pide (null si no lo es).
     */
    public record Alcance(boolean total, UUID idDonante, UUID idEntidad) {

        public static final Alcance PUBLICO = new Alcance(false, null, null);
        public static final Alcance TOTAL = new Alcance(true, null, null);

        /** El filtro pide donaciones de quien consulta (o ve todo): se ven en cualquier estado y con detalle. */
        public boolean veTodo(FiltroDonaciones filtro) {
            return total
                || (idDonante != null && idDonante.equals(filtro.idDonante()))
                || (idEntidad != null && idEntidad.equals(filtro.idEntidad()));
        }

        /** El filtro que se puede ejecutar: si no ve todo, solo las entregadas. */
        public FiltroDonaciones acotar(FiltroDonaciones filtro) {
            return veTodo(filtro) ? filtro : filtro.conEstado(TipoEstadoDonacion.ENTREGADO);
        }

        /** Quien consulta es el donante o la entidad asignada de una donación (o ve todo). */
        public boolean participa(UUID idDonanteDeLaDonacion, UUID idEntidadAsignada) {
            return total
                || (idDonante != null && idDonante.equals(idDonanteDeLaDonacion))
                || (idEntidad != null && idEntidad.equals(idEntidadAsignada));
        }
    }
}
