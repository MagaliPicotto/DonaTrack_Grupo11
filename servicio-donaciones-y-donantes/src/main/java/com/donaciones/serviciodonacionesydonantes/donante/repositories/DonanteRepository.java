package com.donaciones.serviciodonacionesydonantes.donante.repositories;

import java.util.List;

import com.donaciones.serviciodonacionesydonantes.donaciones.dto.OrdenListado;
import java.util.Optional;
import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoPersona;

/**
 * Acceso a {@code donaciones.donante}. El id del donante es el id de su persona (PK compartida).
 * Las búsquedas por documento y email ignoran mayúsculas, igual que las de persona.
 */
public interface DonanteRepository {

    /**
     * Guarda la persona del donante (con su dirección y contactos) y luego el donante. Inserta si es nuevo
     * (queda con el id de su persona) o actualiza si ya existe. Devuelve la instancia gestionada, que puede ser distinta de la recibida.
     */
    Donante guardar(Donante donante);

    Optional<Donante> buscarPorId(UUID id);

    List<Donante> buscarTodos();

    /**
     * Página de donantes (pagina empieza en 0). texto: coincidencia parcial, sin distinguir mayúsculas, en
     * nombre, apellido, nombre completo, razón social o número de documento. tipo: FISICA (humana) o
     * JURIDICA. Los filtros en null no acotan.
     */
    /**
     * Página de donantes. bajas: null solo los activos, true solo los dados de baja, false todos.
     * orden: campo y dirección (nombre, documento o tipo); null ordena por nombre.
     */
    List<Donante> buscarPagina(String texto, TipoPersona tipo, Boolean bajas, OrdenListado orden, int pagina, int tamanio);

    long contar(String texto, TipoPersona tipo, Boolean bajas);

    /**
     * Donante cuya persona tiene ese documento <b>o</b>, si es jurídica, alguno de sus representantes
     * lo tiene (misma regla que usa hoy {@code DonanteService} para detectar documentos repetidos).
     */
    Optional<Donante> buscarPorDocumento(TipoDocumento tipo, String detalle);

    /** Misma regla que {@link #buscarPorDocumento}. */
    boolean existePorDocumento(TipoDocumento tipo, String detalle);

    /** Donante con un contacto de tipo MAIL con ese detalle. */
    Optional<Donante> buscarPorEmail(String email);

    /**
     * Donantes sin notificar cuya última interacción fue hace {@code dias} o más. No filtra por "tiene
     * donaciones": eso se consulta en el repositorio de donaciones.
     */
    List<Donante> buscarInactivosSinNotificar(int dias);

    /**
     * Persona humana de un donante o representante de un donante jurídico, por tipo y número de documento.
     * (Los representantes son personas humanas que no tienen fila en {@code donante}.)
     */
    Optional<PersonaHumana> buscarPersonaHumana(TipoDocumento tipo, String detalle);

    /** Igual que {@link #buscarPersonaHumana} pero buscando solo por número de documento. */
    Optional<PersonaHumana> buscarPersonaHumanaPorNumeroDocumento(String detalle);

    // No hay eliminar: los donantes no se borran (a futuro se desactivará su usuario, el donante sigue existiendo).
}
