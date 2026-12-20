package com.donatrack.cliente.web.admin;

import java.time.LocalDate;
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

    /** Elementos por página de los listados del admin, si no se elige otro. */
    int TAMANIO_PAGINA = 20;

    /** Una página de un listado: numero empieza en 0. */
    record Pagina<T>(List<T> contenido, int numero, int totalPaginas, long totalElementos) {

        /** Página armada en memoria (para implementaciones que ya tienen la lista completa). */
        public static <T> Pagina<T> de(List<T> todos, int numero, int tamanio) {
            int totalPaginas = Math.max(1, (int) Math.ceil(todos.size() / (double) tamanio));
            int desde = Math.min(Math.max(0, numero) * tamanio, todos.size());
            return new Pagina<>(todos.subList(desde, Math.min(desde + tamanio, todos.size())), numero, totalPaginas,
                    todos.size());
        }
    }

    /** Orden pedido para un listado: campo de la API (por ejemplo "nombre") y "asc" o "desc"; campo null: por defecto. */
    record Orden(String campo, String direccion) {

        static final Orden NINGUNO = new Orden(null, null);

        Map<String, String> comoParametros() {
            return campo == null ? Map.of() : Map.of("orden", campo, "direccion", direccion == null ? "asc" : direccion);
        }
    }

    /** Filtros del listado de donaciones. vencimiento: vencidas, proximos-30, mas-30, sin-vencimiento o null. */
    record FiltroDonaciones(String estado, String categoria, String vencimiento) {

        boolean acepta(Donacion d) {
            LocalDate hoy = LocalDate.now();
            boolean estadoOk = estado == null || estado.isBlank() || d.estado().name().equals(estado);
            boolean categoriaOk = categoria == null || categoria.isBlank() || categoria.equals(d.categoria());
            boolean vencimientoOk = switch (vencimiento == null ? "" : vencimiento) {
                case "vencidas" -> d.vencida();
                case "proximos-30" -> d.vencimiento() != null && !d.vencida() && !d.vencimiento().isAfter(hoy.plusDays(30));
                case "mas-30" -> d.vencimiento() != null && d.vencimiento().isAfter(hoy.plusDays(30));
                case "sin-vencimiento" -> d.vencimiento() == null;
                default -> true;
            };
            return estadoOk && categoriaOk && vencimientoOk;
        }
    }

    // ---------------------------------------------------------------- donaciones

    /** Una página de donaciones con los filtros aplicados (en el servicio, en AdminApiRest). */
    default Pagina<Donacion> donaciones(FiltroDonaciones filtro, Orden orden, int pagina, int tamanio) {
        return Pagina.de(donaciones().stream().filter(filtro::acepta).toList(), pagina, tamanio);
    }

    /** Todas las donaciones independientes, de cualquier estado (donaciones: query GraphQL donaciones). */
    List<Donacion> donaciones();

    /** donaciones: query GraphQL donacion(id); vacío si no existe. */
    Optional<Donacion> donacion(String id);

    /**
     * broker: ids de las donaciones en traslado a cuya parada el camión todavía no llegó. Hasta entonces logística no
     * deja registrar la entrega fallida. Por defecto ninguna (no se bloquea: logística igual lo valida).
     */
    default java.util.Set<String> sinLlegadaDelCamion(List<Donacion> donaciones) {
        return java.util.Set.of();
    }

    /** Historial de estados de la donación, del más viejo al más nuevo. */
    List<Transicion> historial(String id);

    /** Donación con su historial (pantalla de detalle). Vacío si no existe. */
    default Optional<DetalleDonacion> detalle(String id) {
        return donacion(id).map(d -> new DetalleDonacion(d, historial(d.id())));
    }

    record DetalleDonacion(Donacion donacion, List<Transicion> historial) {
    }

    default List<Donacion> pendientesDeAsignar() {
        return donaciones().stream().filter(Donacion::pendienteDeAsignar).toList();
    }

    /** Para el panel: las primeras {@code cantidad} pendientes y el total (una sola página). */
    default Pagina<Donacion> pendientesDeAsignar(int cantidad) {
        return Pagina.de(pendientesDeAsignar(), 0, cantidad);
    }

    /** Donaciones con entrega fallida, con el motivo informado. */
    List<Donacion> entregasFallidas();

    /** Para el panel: las primeras {@code cantidad} entregas fallidas y el total (una sola página). */
    default Pagina<Donacion> entregasFallidas(int cantidad) {
        return Pagina.de(entregasFallidas(), 0, cantidad);
    }

    /** Cantidad de entregas fallidas (campana del admin). */
    int cantidadEntregasFallidas();

    /** donaciones: PATCH /donaciones-independientes/{id}/vencida. */
    void marcarVencida(String id);

    /** donaciones: POST /donaciones-independientes/{id}/no-recibida (como la entidad: también la marca en logística). */
    void registrarEntregaFallida(String id, String justificacion);

    /** donaciones: POST /donaciones-independientes/{id}/devolver-al-deposito. */
    void devolverAlDeposito(String id);

    /** donaciones: POST /donantes/{idDonante}/donaciones. Devuelve las donaciones independientes (lotes) generadas. */
    List<Map<String, String>> registrarDonacion(String idDonante, NuevaDonacion datos);

    /** Una donación del registro manual: descripción general, representante (personas jurídicas) y sus bienes. */
    record NuevaDonacion(String descripcion, String tipoDocumentoRepresentante, String documentoRepresentante,
                         List<NuevoBien> bienes) {
    }

    /** Un bien de la donación. vencimiento y usado solo vienen si su subcategoría los pide; foto es opcional. */
    record NuevoBien(String categoria, String subcategoria, String unidad, String descripcion, float cantidad,
                     String vencimiento, Boolean usado, Foto foto) {
    }

    /** Foto de un bien tal como la subió el admin. */
    record Foto(String nombre, String tipo, byte[] contenido) {
    }

    // ---------------------------------------------------------------- categorías

    /** donaciones: GET /categorias y /categorias/{nombre}/subcategorias, ordenadas por nombre. */
    Map<String, List<String>> categorias();

    /** donaciones: POST /categorias. */
    void crearCategoria(String nombre);

    /** donaciones: POST /categorias/{nombre}/subcategorias. datoRequerido: VENCIMIENTO, ESTADO o NINGUNO. */
    void crearSubcategoria(String categoria, String nombre, String unidadMedida, String datoRequerido);

    /** donaciones: GET /donaciones-independientes?ids=...; id → donación (las que no existen no vienen). */
    default Map<String, Donacion> donacionesPorIds(java.util.Collection<String> ids) {
        return Map.of();
    }

    /** Un bien de una donación. foto: nombre del archivo en donaciones (GET /fotos/bienes/{nombre}) o null. */
    record BienDonado(String descripcion, float cantidad, String unidad, LocalDate vencimiento, Boolean usado, String foto) {

        /** Ej.: "20 kg", "1,5 l", "3 unidades". */
        public String cantidadTexto() {
            String numero = cantidad == Math.floor(cantidad) ? String.valueOf((long) cantidad) : String.valueOf(cantidad).replace('.', ',');
            return numero + " " + AdminDatos.unidadEtiqueta(unidad);
        }

        /** "Vence el 10/12/2026", "Nuevo", "Usado" o null si la subcategoría no pide nada. */
        public String extraTexto() {
            if (vencimiento != null) {
                return "Vence el " + vencimiento.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            }
            return usado == null ? null : (usado ? "Usado" : "Nuevo");
        }
    }

    /**
     * Los bienes de esta donación independiente (con su foto, si tiene). Todos son de la misma subcategoría: la
     * donación que registró el admin se separa por subcategoría. Vacía si el servicio no los da.
     */
    default List<BienDonado> bienesDeLaDonacion(String id) {
        return List.of();
    }

    /** Una subcategoría con lo que pide al donar un bien: VENCIMIENTO, ESTADO o NINGUNO. */
    record SubcategoriaInfo(String categoria, String nombre, String unidad, String datoRequerido) {
    }

    /**
     * Todas las subcategorías con su unidad y el dato que piden al donar. Sin ese dato en el servicio:
     * alimentos piden vencimiento y el resto, estado.
     */
    default List<SubcategoriaInfo> subcategoriasInfo() {
        return categorias().entrySet().stream()
                .flatMap(e -> e.getValue().stream().map(s -> new SubcategoriaInfo(e.getKey(), s, "UNIDAD",
                        "Alimentos".equalsIgnoreCase(e.getKey()) ? "VENCIMIENTO" : "ESTADO")))
                .toList();
    }

    // ---------------------------------------------------------------- donantes

    /** donaciones: GET /donantes (todas las páginas). */
    default List<Donante> donantes() {
        return donantes(null);
    }

    /** Busca por nombre, apellido, razón social o documento (parámetro q del servicio); sin texto trae todos. */
    List<Donante> donantes(String q);

    /** Una página de la búsqueda de donantes. */
    /** estado: activos (por defecto), bajas o todos. */
    default Pagina<Donante> donantes(String q, String estado, Orden orden, int pagina, int tamanio) {
        return Pagina.de(donantes(q), pagina, tamanio);
    }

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

    /** donaciones: PATCH /donantes/{id}/reactivar (deshace la baja y vuelve a habilitar su usuario). */
    default void reactivarDonante(String id) {
        throw new UnsupportedOperationException("reactivarDonante");
    }

    /** donaciones: POST /donantes/importar (CSV). Devuelve el resumen que informa el servicio. */
    ResumenImportacion importarDonantes(String nombreArchivo, byte[] contenido);

    /**
     * Resultado de importar donantes. yaExistian: mismo email que uno registrado (se actualizaron sus datos);
     * omitidos: el documento ya lo tiene otra persona; detalle: "Fila N: motivo" de omitidos y errores.
     */
    record ResumenImportacion(int filasLeidas, int agregados, int yaExistian, int omitidos, int conError,
                              List<String> detalle, String mensaje) implements java.io.Serializable {
    }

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

    /** Una página de la búsqueda de entidades. */
    /** estado: activas (por defecto) o bajas. */
    default Pagina<Entidad> entidades(String q, String estado, Orden orden, int pagina, int tamanio) {
        return Pagina.de(entidades(q), pagina, tamanio);
    }

    /** donaciones: GET /entidades/{id} y sus necesidades; vacío si no existe. */
    Optional<Entidad> entidad(String id);

    /** donaciones: POST /entidades?conUsuario=true (alta por el admin: crea el usuario y manda la bienvenida). */
    void crearEntidad(EntidadForm form);

    /** donaciones: PUT /entidades/{id}. */
    void modificarEntidad(String id, EntidadForm form);

    /** donaciones: DELETE /entidades/{id}. */
    void darDeBajaEntidad(String id);

    /** donaciones: PATCH /entidades/{id}/reactivar (deshace la baja y vuelve a habilitar su usuario). */
    default void reactivarEntidad(String id) {
        throw new UnsupportedOperationException("reactivarEntidad");
    }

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

    /** autenticación: GET /choferes (para elegir los choferes habilitados de cada camión). */
    default List<AdminDatos.Chofer> choferes() {
        return List.of();
    }

    // ---------------------------------------------------------------- usuarios internos (choferes y administradores)

    /** autenticación: GET /choferes o GET /admins (solo los activos). tipo: "choferes" o "admins". */
    default List<AdminDatos.UsuarioInterno> usuariosInternos(String tipo) {
        return usuariosInternos(tipo, false);
    }

    /** bajas: false = activos, true = dados de baja (autenticación: ?estado=bajas). */
    default List<AdminDatos.UsuarioInterno> usuariosInternos(String tipo, boolean bajas) {
        throw new UnsupportedOperationException("usuariosInternos");
    }

    /** autenticación: PATCH /{tipo}/{id}/reactivar (vuelve a poder iniciar sesión). */
    default void reactivarUsuarioInterno(String tipo, String id) {
        throw new UnsupportedOperationException("reactivarUsuarioInterno");
    }

    /** autenticación: GET /{tipo}/{id}; vacío si no existe. */
    default Optional<AdminDatos.UsuarioInterno> usuarioInterno(String tipo, String id) {
        return usuariosInternos(tipo).stream().filter(u -> u.id().equals(id)).findFirst();
    }

    /** autenticación: POST /choferes (le llega por mail una contraseña temporal). */
    default void crearChofer(String nombre, String apellido, String email) {
        throw new UnsupportedOperationException("crearChofer");
    }

    /** autenticación: POST /admins (le llega por mail una contraseña temporal, igual que a los choferes). */
    default void crearAdmin(String nombre, String apellido, String email) {
        throw new UnsupportedOperationException("crearAdmin");
    }

    /** autenticación: PUT /{tipo}/{id} (email, nombre y apellido). */
    default void modificarUsuarioInterno(String tipo, String id, String nombre, String apellido, String email) {
        throw new UnsupportedOperationException("modificarUsuarioInterno");
    }

    /** autenticación: DELETE /{tipo}/{id} (baja lógica: ya no puede iniciar sesión). */
    default void darDeBajaUsuarioInterno(String tipo, String id) {
        throw new UnsupportedOperationException("darDeBajaUsuarioInterno");
    }

    /** broker: PATCH /rutas/chofer (pasa la ruta de un día a otro chofer). */
    default void reasignarChofer(String patente, LocalDate fecha, String idChofer) {
        throw new UnsupportedOperationException("reasignarChofer");
    }

    /** broker: GET /rutas?patente&fecha de cada camión, para hoy; los camiones sin ruta no aparecen. */
    List<RutaCamion> rutasDelDia();

    /**
     * Rutas de todos los camiones para una fecha, con sus paradas en orden de recorrido y la ubicación de cada
     * camión. (En AdminApiRest: broker /camiones, /rutas, /entregas, /camiones/{patente}/ubicacion; entidades de
     * donaciones.)
     */
    default List<AdminDatos.RutaDetalle> rutas(LocalDate fecha) {
        return rutasDelDia().stream()
                .map(r -> new AdminDatos.RutaDetalle(r.patente(), r.fecha(), List.of(), null, null)).toList();
    }

    // ---------------------------------------------------------------- ranking y panel

    /** incentivos: GET /ranking?mes&anio; vacío si todavía no se generó. */
    List<PosicionRanking> ranking(YearMonth periodo);

    /** incentivos: GET /ranking (sin mes). Los meses que tienen ranking generado, del más nuevo al más viejo. */
    default List<YearMonth> periodosConRanking() {
        return List.of();
    }

    /** Donaciones registradas por mes, últimos seis meses (incentivos: GET /estadisticas/sistema). */
    List<MesCantidad> donacionesPorMes();

    /** Donaciones entregadas por mes, últimos seis meses. */
    List<MesCantidad> entregadasPorMes();

    /** donaciones: total de entidades registradas. */
    int cantidadEntidades();

}
