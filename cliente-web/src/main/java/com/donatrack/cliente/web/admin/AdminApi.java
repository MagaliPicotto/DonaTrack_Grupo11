package com.donatrack.cliente.web.admin;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.donatrack.cliente.web.admin.AdminDatos.Camion;
import com.donatrack.cliente.web.admin.AdminDatos.Donacion;
import com.donatrack.cliente.web.admin.AdminDatos.Donante;
import com.donatrack.cliente.web.admin.AdminDatos.Entidad;
import com.donatrack.cliente.web.admin.AdminDatos.MesCantidad;
import com.donatrack.cliente.web.admin.AdminDatos.PosicionRanking;
import com.donatrack.cliente.web.admin.AdminDatos.Recomendacion;
import com.donatrack.cliente.web.admin.AdminDatos.RutaCamion;
import com.donatrack.cliente.web.admin.AdminDatos.Transicion;

/**
 * Todo lo que el panel de administración necesita de los servicios (donaciones, incentivos y broker de logística).
 * Las fallas salen como ConexionException (ya dejaron su aviso); los controllers deciden qué hacer.
 */
public interface AdminApi {

    // ---------------------------------------------------------------- donaciones

    /** Todas las donaciones independientes, de cualquier estado (donaciones: GET /donaciones-independientes). */
    List<Donacion> donaciones();

    /** donaciones: GET /donaciones-independientes/{id}; vacío si no existe. */
    Optional<Donacion> donacion(String id);

    /** donaciones: GET /donaciones-independientes/{id}/historial. */
    List<Transicion> historial(String id);

    default List<Donacion> pendientesDeAsignar() {
        return donaciones().stream().filter(Donacion::pendienteDeAsignar).toList();
    }

    /** Donaciones con entrega fallida, con el motivo informado. */
    List<Donacion> entregasFallidas();

    /** Cantidad de entregas fallidas (campana del admin). */
    int cantidadEntregasFallidas();

    /** donaciones: PATCH /donaciones-independientes/{id}/vencida. */
    void marcarVencida(String id);

    /** donaciones: PATCH /donaciones-independientes/entrega-fallida. */
    void registrarEntregaFallida(String id, String justificacion);

    /** donaciones: POST /donaciones-independientes/{id}/devolver-al-deposito. */
    void devolverAlDeposito(String id);

    /** donaciones: POST /donantes/{idDonante}/donaciones. Devuelve las donaciones independientes (lotes) generadas. */
    List<Map<String, String>> registrarDonacion(String idDonante, NuevaDonacion datos);

    /** Datos del bien del formulario de registro manual de una donación. */
    record NuevaDonacion(String categoria, String subcategoria, String unidad, String descripcion, float cantidad,
                         String vencimiento, Boolean usado, String tipoDocumentoRepresentante,
                         String documentoRepresentante) {
    }

    // ---------------------------------------------------------------- categorías

    /** donaciones: GET /categorias y /categorias/{nombre}/subcategorias, ordenadas por nombre. */
    Map<String, List<String>> categorias();

    /** donaciones: POST /categorias. */
    void crearCategoria(String nombre);

    /** donaciones: POST /categorias/{nombre}/subcategorias. */
    void crearSubcategoria(String categoria, String nombre, String unidadMedida);

    // ---------------------------------------------------------------- donantes

    /** donaciones: GET /donantes (todas las páginas). */
    default List<Donante> donantes() {
        return donantes(null);
    }

    /** Busca por nombre, apellido, razón social o documento (parámetro q del servicio); sin texto trae todos. */
    List<Donante> donantes(String q);

    /** donaciones: GET /donantes/{id}; vacío si no existe. */
    Optional<Donante> donante(String id);

    /** Formulario precargado para editar al donante. */
    Optional<DonanteForm> formularioDonante(String id);

    /** donaciones: POST /donantes?conUsuario=true (alta por el admin: crea el usuario y manda la bienvenida). */
    void crearDonante(DonanteForm form);

    /** donaciones: PUT /donantes/{id}. */
    void modificarDonante(String id, DonanteForm form);

    /** donaciones: DELETE /donantes/{id}. */
    void darDeBajaDonante(String id);

    /** donaciones: POST /donantes/importar (CSV). Devuelve el resumen que informa el servicio. */
    String importarDonantes(String nombreArchivo, byte[] contenido);

    default List<Donacion> donacionesDeDonante(String idDonante) {
        return donaciones().stream().filter(d -> idDonante.equals(d.idDonante())).toList();
    }

    // ---------------------------------------------------------------- entidades

    /** donaciones: GET /entidades (todas las páginas). */
    default List<Entidad> entidades() {
        return entidades(null);
    }

    /** Busca por texto (parámetro q del servicio); sin texto trae todas. */
    List<Entidad> entidades(String q);

    /** donaciones: GET /entidades/{id} y sus necesidades; vacío si no existe. */
    Optional<Entidad> entidad(String id);

    /** donaciones: POST /entidades?conUsuario=true (alta por el admin: crea el usuario y manda la bienvenida). */
    void crearEntidad(EntidadForm form);

    /** donaciones: PUT /entidades/{id}. */
    void modificarEntidad(String id, EntidadForm form);

    /** donaciones: DELETE /entidades/{id}. */
    void darDeBajaEntidad(String id);

    // ---------------------------------------------------------------- asignación

    /** donaciones: GET /asignaciones/posibles/{idDonacion}. */
    Recomendacion recomendacion(String idDonacion);

    /** donaciones: POST /asignaciones/asignar. */
    void asignar(String idDonacion, String idNecesidad);

    // ---------------------------------------------------------------- camiones y rutas (broker)

    List<Camion> camiones();

    Optional<Camion> camion(String patente);

    void agregarCamion(Camion camion);

    void modificarCamion(Camion camion);

    void eliminarCamion(String patente);

    /** broker: GET /rutas?patente&fecha de cada camión, para hoy; los camiones sin ruta no aparecen. */
    List<RutaCamion> rutasDelDia();

    // ---------------------------------------------------------------- ranking y panel

    /** incentivos: GET /ranking?mes&anio; vacío si todavía no se generó. */
    List<PosicionRanking> ranking(YearMonth periodo);

    /** Donaciones registradas por mes, últimos seis meses (incentivos: GET /estadisticas/sistema). */
    List<MesCantidad> donacionesPorMes();

    /** Donaciones entregadas por mes, últimos seis meses. */
    List<MesCantidad> entregadasPorMes();

    /** donaciones: total de entidades registradas. */
    int cantidadEntidades();

}
