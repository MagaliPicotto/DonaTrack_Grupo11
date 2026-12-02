package com.donatrack.cliente.web.admin;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Primary;

import com.donatrack.cliente.web.admin.AdminDatos.Camion;
import com.donatrack.cliente.web.admin.AdminDatos.Donacion;
import com.donatrack.cliente.web.admin.AdminDatos.Donante;
import com.donatrack.cliente.web.admin.AdminDatos.Entidad;
import com.donatrack.cliente.web.admin.AdminDatos.MesCantidad;
import com.donatrack.cliente.web.admin.AdminDatos.NecesidadEntidad;
import com.donatrack.cliente.web.admin.AdminDatos.OpcionAsignacion;
import com.donatrack.cliente.web.admin.AdminDatos.PosicionRanking;
import com.donatrack.cliente.web.admin.AdminDatos.Recomendacion;
import com.donatrack.cliente.web.admin.AdminDatos.RutaCamion;
import com.donatrack.cliente.web.admin.AdminDatos.Transicion;

/** AdminApi en memoria para los tests de vistas: datos fijos, sin servicios. Las acciones solo se registran. */
@TestConfiguration
@Primary
public class AdminApiDePrueba implements AdminApi {

    public static final String PENDIENTE = "11111111-1111-1111-1111-111111111111";
    public static final String FALLIDA = "22222222-2222-2222-2222-222222222222";
    public static final String ENTREGADA = "33333333-3333-3333-3333-333333333333";
    public static final String DONANTE = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa";
    public static final String ENTIDAD = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb";
    public static final String DONANTE_BAJA = "cccccccc-cccc-cccc-cccc-cccccccccccc";
    public static final String ENTIDAD_BAJA = "dddddddd-dddd-dddd-dddd-dddddddddddd";

    final List<String> acciones = new ArrayList<>();

    private static final List<Donacion> DONACIONES = List.of(
            new Donacion(PENDIENTE, "D-11111111", "Arroz 1 kg", "Alimentos", "Arroz", "Arcos Plateados S.A.", DONANTE,
                    LocalDate.now().minusDays(3), LocalDate.now().plusDays(60), EstadoDonacion.EN_DEPOSITO, null, null, null),
            new Donacion(FALLIDA, "D-22222222", "Camperas", "Ropa", "Abrigo", "Arcos Plateados S.A.", DONANTE,
                    LocalDate.now().minusDays(9), null, EstadoDonacion.ENTREGA_FALLIDA, "Comedor Norte", "AB123CD", "Nadie respondió"),
            new Donacion(ENTREGADA, "D-33333333", "Leche", "Alimentos", "Leche", "Arcos Plateados S.A.", DONANTE,
                    LocalDate.now().minusDays(20), LocalDate.now().plusDays(5), EstadoDonacion.ENTREGADO, "Comedor Norte", "AB123CD", null));

    private static final Donante UN_DONANTE = new Donante(DONANTE, "Arcos Plateados S.A.", "Empresa", true, 0, 3, 0, null,
            "CUIT 30-12345678-9", "San Martín 100, Rosario", "contacto@arcos.com", "341 555 0000", "MAIL", List.of());

    private static final Donante DONANTE_DADO_DE_BAJA = new Donante(DONANTE_BAJA, "Lucía Gómez", "Persona", false, 0, 1, 0, null,
            "DNI 30111222", "Mitre 50, Rosario", "lucia@mail.com", null, "MAIL", List.of(), LocalDate.of(2026, 11, 20));

    private static final Entidad ENTIDAD_DADA_DE_BAJA = new Entidad(ENTIDAD_BAJA, "Hogar del Sur", "30-70000000-1", "ONG", "Hogar",
            "Sarmiento 10", "Rosario", "Santa Fe", null, "sur@hogar.org", null, 0, List.of(), List.of(), LocalDate.of(2026, 11, 21));

    private static final Entidad UNA_ENTIDAD = new Entidad(ENTIDAD, "Comedor Norte", "30-71234567-1", "ONG", "Comedor", "Belgrano 200",
            "Rosario", "Santa Fe", "341 555 1111", "norte@comedor.org", null, 4, List.of(),
            List.of(new NecesidadEntidad("Arroz", "Para viandas", "Recurrente", 10, 40, "KILOGRAMO")));

    private static final Camion UN_CAMION = new Camion("AB123CD", 16, 2.5, 3000, true);

    @Override
    public List<Donacion> donaciones() {
        return DONACIONES;
    }

    @Override
    public Optional<Donacion> donacion(String id) {
        return DONACIONES.stream().filter(d -> d.id().equals(id)).findFirst();
    }

    @Override
    public List<Transicion> historial(String id) {
        return List.of(new Transicion("En depósito", "warning", "01/01/2026", null));
    }

    @Override
    public List<Donacion> entregasFallidas() {
        return List.of(DONACIONES.get(1));
    }

    @Override
    public int cantidadEntregasFallidas() {
        return 1;
    }

    @Override
    public void marcarVencida(String id) {
        acciones.add("vencida " + id);
    }

    @Override
    public void registrarEntregaFallida(String id, String justificacion) {
        acciones.add("fallida " + id);
    }

    @Override
    public void devolverAlDeposito(String id) {
        acciones.add("devolver " + id);
    }

    @Override
    public List<Map<String, String>> registrarDonacion(String idDonante, NuevaDonacion datos) {
        acciones.add("registrar " + idDonante);
        return List.of(Map.of("id", PENDIENTE, "estado", "EN_DEPOSITO"));
    }

    @Override
    public Map<String, List<String>> categorias() {
        return Map.of("Alimentos", List.of("Arroz", "Leche"), "Ropa", List.of("Abrigo"));
    }

    @Override
    public void crearCategoria(String nombre) {
        acciones.add("categoria " + nombre);
    }

    @Override
    public void crearSubcategoria(String categoria, String nombre, String unidadMedida) {
        acciones.add("subcategoria " + nombre);
    }

    @Override
    public List<Donante> donantes(String q) {
        return q == null || UN_DONANTE.nombre().toLowerCase().contains(q.toLowerCase()) ? List.of(UN_DONANTE) : List.of();
    }

    @Override
    public Pagina<Donante> donantes(String q, String estado, Orden orden, int pagina, int tamanio) {
        return Pagina.de("bajas".equals(estado) ? List.of(DONANTE_DADO_DE_BAJA) : donantes(q), pagina, tamanio);
    }

    @Override
    public Optional<Donante> donante(String id) {
        if (DONANTE_BAJA.equals(id)) {
            return Optional.of(DONANTE_DADO_DE_BAJA);
        }
        return DONANTE.equals(id) ? Optional.of(UN_DONANTE) : Optional.empty();
    }

    @Override
    public void reactivarDonante(String id) {
        acciones.add("reactivar donante " + id);
    }

    @Override
    public Optional<DonanteForm> formularioDonante(String id) {
        if (!DONANTE.equals(id)) {
            return Optional.empty();
        }
        DonanteForm f = new DonanteForm();
        f.setTipo(DonanteForm.JURIDICA);
        f.setRazonSocial("Arcos Plateados S.A.");
        return Optional.of(f);
    }

    @Override
    public void crearDonante(DonanteForm form) {
        acciones.add("crear donante");
    }

    @Override
    public void modificarDonante(String id, DonanteForm form) {
        acciones.add("modificar donante " + id);
    }

    @Override
    public void darDeBajaDonante(String id) {
        acciones.add("baja donante " + id);
    }

    @Override
    public ResumenImportacion importarDonantes(String nombreArchivo, byte[] contenido) {
        return new ResumenImportacion(3, 3, 0, 0, 0, List.of(), "Importados: 3");
    }

    @Override
    public List<Entidad> entidades(String q) {
        return q == null || UNA_ENTIDAD.razonSocial().toLowerCase().contains(q.toLowerCase()) ? List.of(UNA_ENTIDAD) : List.of();
    }

    @Override
    public Pagina<Entidad> entidades(String q, String estado, Orden orden, int pagina, int tamanio) {
        return Pagina.de("bajas".equals(estado) ? List.of(ENTIDAD_DADA_DE_BAJA) : entidades(q), pagina, tamanio);
    }

    @Override
    public Optional<Entidad> entidad(String id) {
        if (ENTIDAD_BAJA.equals(id)) {
            return Optional.of(ENTIDAD_DADA_DE_BAJA);
        }
        return ENTIDAD.equals(id) ? Optional.of(UNA_ENTIDAD) : Optional.empty();
    }

    @Override
    public void reactivarEntidad(String id) {
        acciones.add("reactivar entidad " + id);
    }

    @Override
    public void modificarEntidad(String id, EntidadForm form) {
        acciones.add("modificar entidad " + id);
    }

    @Override
    public void crearEntidad(EntidadForm form) {
        acciones.add("crear entidad");
    }

    @Override
    public void darDeBajaEntidad(String id) {
        acciones.add("baja entidad " + id);
    }

    @Override
    public Recomendacion recomendacion(String idDonacion) {
        return PENDIENTE.equals(idDonacion)
                ? new Recomendacion(List.of(new OpcionAsignacion("nec-1", "Comedor Norte", "Arroz", "Para viandas")))
                : Recomendacion.sinOpciones();
    }

    @Override
    public void asignar(String idDonacion, String idNecesidad) {
        acciones.add("asignar " + idDonacion + " " + idNecesidad);
    }

    @Override
    public List<Camion> camiones() {
        return List.of(UN_CAMION);
    }

    @Override
    public Optional<Camion> camion(String patente) {
        return UN_CAMION.patente().equals(patente) ? Optional.of(UN_CAMION) : Optional.empty();
    }

    @Override
    public void agregarCamion(Camion camion) {
        acciones.add("camion " + camion.patente());
    }

    @Override
    public void modificarCamion(Camion camion) {
        acciones.add("modificar camion " + camion.patente() + " disponible=" + camion.disponible());
    }

    @Override
    public void eliminarCamion(String patente) {
        acciones.add("baja camion " + patente);
    }

    @Override
    public List<RutaCamion> rutasDelDia() {
        return List.of(new RutaCamion("AB123CD", LocalDate.now(), 3));
    }

    @Override
    public List<PosicionRanking> ranking(YearMonth periodo) {
        return List.of(new PosicionRanking(1, "Arcos Plateados S.A.", "Transformador", 12),
                new PosicionRanking(2, "Sofía Pérez", "Sostenedor", 8));
    }

    @Override
    public List<MesCantidad> donacionesPorMes() {
        return List.of(new MesCantidad("Jun", 4), new MesCantidad("Jul", 6));
    }

    @Override
    public List<MesCantidad> entregadasPorMes() {
        return List.of(new MesCantidad("Jun", 3), new MesCantidad("Jul", 5));
    }

    @Override
    public int cantidadEntidades() {
        return 1;
    }

}
