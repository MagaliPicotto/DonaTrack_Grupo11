package com.donaciones.serviciodonacionesydonantes.donaciones.graphql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.graphql.GraphQlAutoConfiguration;
import org.springframework.boot.autoconfigure.graphql.servlet.GraphQlWebMvcAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.autorizacion.models.Rol;
import com.donaciones.serviciodonacionesydonantes.autorizacion.models.UsuarioLogueado;
import com.donaciones.serviciodonacionesydonantes.autorizacion.services.AlcanceDonaciones;
import com.donaciones.serviciodonacionesydonantes.autorizacion.services.GestorUsuarioActual;
import com.donaciones.serviciodonacionesydonantes.config.GraphQlConfig;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.DonacionResponse;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.DonacionResponseMapper;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.OrdenListado;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EstadoDonacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.TipoEstadoDonacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.repositories.FiltroDonaciones;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonaciones;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.excepciones.ErroresGraphQl;
import com.donaciones.serviciodonacionesydonantes.excepciones.NoAutenticadoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.ServicioExternoException;
import com.donaciones.serviciodonacionesydonantes.persona.dto.PersonaUsuarioResponse;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;
import com.donaciones.serviciodonacionesydonantes.persona.services.GestorPersonas;
import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.AutenticacionProperties;
import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.ClienteAutenticacion;

/**
 * POST /graphql de punta a punta (sin base): pasa por el InterceptorAutorizacion, así que se prueba también que quien
 * pide llega a los resolvers.
 */
@WebMvcTest(controllers = DonacionesGraphQlController.class)
@ImportAutoConfiguration({GraphQlAutoConfiguration.class, GraphQlWebMvcAutoConfiguration.class})
@Import({GestorUsuarioActual.class, AlcanceDonaciones.class, GraphQlConfig.class, ErroresGraphQl.class})
@EnableConfigurationProperties(AutenticacionProperties.class)
class DonacionesGraphQlTest {

    private static final UUID ID_1 = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID ID_2 = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID DONANTE = UUID.fromString("00000000-0000-0000-0000-0000000000d1");
    private static final UUID OTRO_DONANTE = UUID.fromString("00000000-0000-0000-0000-0000000000d2");
    private static final UUID ENTIDAD = UUID.fromString("00000000-0000-0000-0000-0000000000e1");

    private static final String LISTADO = """
        query($filtro: FiltroDonaciones) {
          donaciones(filtro: $filtro) {
            contenido { id estado donante { id nombre } historial { estado } }
          }
        }""";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;

    @MockitoBean
    private ClienteAutenticacion clienteAutenticacion;
    @MockitoBean
    private GestorPersonas gestorPersonas;
    @MockitoBean
    private GestorDonaciones gestorDonaciones;
    @MockitoBean
    private GestorAsignacion gestorAsignacion;
    @MockitoBean
    private DonacionResponseMapper mapper;

    private final DonacionIndependiente donacion1 = mock(DonacionIndependiente.class);
    private final DonacionIndependiente donacion2 = mock(DonacionIndependiente.class);

    @BeforeEach
    void donacionesEncontradas() {
        when(gestorDonaciones.buscarDonacionesIndependientes(any(), anyInt(), anyInt()))
            .thenReturn(List.of(donacion1, donacion2));
        when(mapper.sinAsignacion(donacion1)).thenReturn(respuesta(ID_1, "EN_DEPOSITO"));
        when(mapper.sinAsignacion(donacion2)).thenReturn(respuesta(ID_2, "ENTREGADO"));
    }

    @Test
    void anonimoSoloVeEntregadasSinNombreNiHistorial() throws Exception {
        consultar(LISTADO, Map.of("filtro", Map.of("estado", "EN_DEPOSITO")), null)
            .andExpect(jsonPath("$.errors").doesNotExist())
            .andExpect(jsonPath("$.data.donaciones.contenido[0].donante.id").value(DONANTE.toString()))
            .andExpect(jsonPath("$.data.donaciones.contenido[0].donante.nombre").value(nullValue()))
            .andExpect(jsonPath("$.data.donaciones.contenido[0].historial").value(nullValue()));

        assertThat(filtroBuscado().estado()).isEqualTo(TipoEstadoDonacion.ENTREGADO);
        verify(gestorDonaciones, never()).historialesDeEstados(anyCollection());
    }

    @Test
    void adminVeTodosLosEstadosConNombreEHistorial() throws Exception {
        when(clienteAutenticacion.autorizar(eq("token-admin"), anyList()))
            .thenReturn(new UsuarioLogueado("u-admin", "admin@x", Rol.ADMIN));
        EstadoDonacion enDeposito = estadoEnDeposito();
        when(gestorDonaciones.historialesDeEstados(List.of(ID_1, ID_2))).thenReturn(Map.of(ID_1, List.of(enDeposito)));

        consultar(LISTADO, Map.of("filtro", Map.of("estado", "EN_DEPOSITO")), "token-admin")
            .andExpect(jsonPath("$.errors").doesNotExist())
            .andExpect(jsonPath("$.data.donaciones.contenido[0].donante.nombre").value("Ana Pérez"))
            .andExpect(jsonPath("$.data.donaciones.contenido[0].historial[0].estado").value("EN_DEPOSITO"))
            .andExpect(jsonPath("$.data.donaciones.contenido[1].historial", hasSize(0)));

        assertThat(filtroBuscado().estado()).isEqualTo(TipoEstadoDonacion.EN_DEPOSITO);
        verify(gestorDonaciones).historialesDeEstados(List.of(ID_1, ID_2));
    }

    @Test
    void elTokenInternoVeTodo() throws Exception {
        consultar(LISTADO, Map.of("filtro", Map.of("estado", "VENCIDO")), "donatrack-token-interno-dev")
            .andExpect(jsonPath("$.data.donaciones.contenido[0].donante.nombre").value("Ana Pérez"));

        assertThat(filtroBuscado().estado()).isEqualTo(TipoEstadoDonacion.VENCIDO);
    }

    @Test
    void unTokenInvalidoEs401YNoSeBusca() throws Exception {
        when(clienteAutenticacion.autorizar(eq("vencido"), anyList()))
            .thenThrow(new NoAutenticadoException("El token es inválido, venció o la sesión fue cerrada."));

        mvc.perform(pedido(LISTADO, null, "vencido"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.detail").value(containsString("sesión")));

        verify(gestorDonaciones, never()).buscarDonacionesIndependientes(any(), anyInt(), anyInt());
    }

    @Test
    void siAutenticacionNoRespondeConTokenEs502() throws Exception {
        when(clienteAutenticacion.autorizar(eq("token-admin"), anyList()))
            .thenThrow(new ServicioExternoException("No se pudo autorizar el pedido en el servicio de autenticación", null));

        mvc.perform(pedido(LISTADO, null, "token-admin")).andExpect(status().isBadGateway());

        verify(gestorDonaciones, never()).buscarDonacionesIndependientes(any(), anyInt(), anyInt());
    }

    @Test
    void elDonanteVeLasSuyasEnCualquierEstadoPeroNoLasAjenas() throws Exception {
        when(clienteAutenticacion.autorizar(eq("token-donante"), anyList()))
            .thenReturn(new UsuarioLogueado("u-donante", "d@x", Rol.DONANTE));
        when(gestorPersonas.porUsuario("u-donante"))
            .thenReturn(Optional.of(new PersonaUsuarioResponse(UUID.randomUUID(), "u-donante", "HUMANA", DONANTE, null)));

        consultar(LISTADO, Map.of("filtro", Map.of("estado", "EN_DEPOSITO", "idDonante", DONANTE.toString())),
                "token-donante")
            .andExpect(jsonPath("$.data.donaciones.contenido[0].donante.nombre").value("Ana Pérez"));
        assertThat(filtroBuscado().estado()).isEqualTo(TipoEstadoDonacion.EN_DEPOSITO);

        consultar(LISTADO, Map.of("filtro", Map.of("estado", "EN_DEPOSITO", "idDonante", OTRO_DONANTE.toString())),
                "token-donante")
            .andExpect(jsonPath("$.data.donaciones.contenido[0].donante.nombre").value(nullValue()));
        assertThat(ultimoFiltroBuscado().estado()).isEqualTo(TipoEstadoDonacion.ENTREGADO);
    }

    @Test
    void laEntidadVeLasAsignadasEnCualquierEstado() throws Exception {
        when(clienteAutenticacion.autorizar(eq("token-entidad"), anyList()))
            .thenReturn(new UsuarioLogueado("u-entidad", "e@x", Rol.ENTIDAD_BENEFICIARIA));
        when(gestorPersonas.porUsuario("u-entidad"))
            .thenReturn(Optional.of(new PersonaUsuarioResponse(UUID.randomUUID(), "u-entidad", "JURIDICA", null, ENTIDAD)));

        consultar(LISTADO, Map.of("filtro", Map.of("estado", "EN_TRASLADO", "idEntidad", ENTIDAD.toString())),
                "token-entidad")
            .andExpect(jsonPath("$.data.donaciones.contenido", hasSize(2)));

        assertThat(filtroBuscado().estado()).isEqualTo(TipoEstadoDonacion.EN_TRASLADO);
    }

    @Test
    void sinPedirTotalesNiAsignacionNoSeConsultan() throws Exception {
        consultar("{ donaciones { contenido { id } pagina tamanio } }", null, null)
            .andExpect(jsonPath("$.data.donaciones.tamanio").value(20));

        verify(gestorDonaciones, never()).contarDonacionesIndependientes(any());
        verify(gestorAsignacion, never()).buscarRealizadas(anyCollection());
    }

    @Test
    void losTotalesSeCuentanUnaVezSiSePiden() throws Exception {
        when(gestorDonaciones.contarDonacionesIndependientes(any())).thenReturn(45L);

        consultar("{ donaciones(tamanio: 20) { totalElementos totalPaginas } }", null, null)
            .andExpect(jsonPath("$.data.donaciones.totalElementos").value(45))
            .andExpect(jsonPath("$.data.donaciones.totalPaginas").value(3));

        verify(gestorDonaciones).contarDonacionesIndependientes(any());
    }

    @Test
    void laAsignacionDeTodaLaPaginaSeBuscaEnUnaSolaConsulta() throws Exception {
        Asignacion asignacion = asignacion();
        when(gestorAsignacion.buscarRealizadas(List.of(ID_1, ID_2))).thenReturn(Map.of(ID_2, asignacion));

        consultar("{ donaciones { contenido { id asignacion { fecha entidad { id razonSocial cuit } } } } }", null, null)
            .andExpect(jsonPath("$.errors").doesNotExist())
            .andExpect(jsonPath("$.data.donaciones.contenido[0].asignacion").value(nullValue()))
            .andExpect(jsonPath("$.data.donaciones.contenido[1].asignacion.fecha").value("2026-11-20"))
            .andExpect(jsonPath("$.data.donaciones.contenido[1].asignacion.entidad.razonSocial").value("Comedor Sol"))
            .andExpect(jsonPath("$.data.donaciones.contenido[1].asignacion.entidad.cuit").value("30-11111111-1"));

        verify(gestorAsignacion).buscarRealizadas(List.of(ID_1, ID_2));
    }

    @Test
    void elOrdenLlegaAlFiltro() throws Exception {
        consultar("{ donaciones(orden: {campo: VENCIMIENTO, direccion: ASC}) { pagina } }", null, null)
            .andExpect(jsonPath("$.data.donaciones.pagina").value(0));

        assertThat(filtroBuscado().orden()).isEqualTo(new OrdenListado("vencimiento", false));
    }

    @Test
    void unTamanioFueraDeRangoEsBadRequest() throws Exception {
        consultar("{ donaciones(tamanio: 101) { pagina } }", null, null)
            .andExpect(jsonPath("$.errors[0].extensions.classification").value("BAD_REQUEST"))
            .andExpect(jsonPath("$.errors[0].message").value(containsString("tamanio")));
    }

    @Test
    void unaFechaInvalidaSeRechazaAntesDeBuscar() throws Exception {
        consultar("{ donaciones(filtro: {registradaDesde: \"31/12/2026\"}) { pagina } }", null, null)
            .andExpect(jsonPath("$.errors[0].message").value(containsString("Date")));

        verify(gestorDonaciones, never()).buscarDonacionesIndependientes(any(), anyInt(), anyInt());
    }

    @Test
    void unaDonacionNoEntregadaNoLaVeUnAnonimo() throws Exception {
        when(gestorDonaciones.buscarDonacionIndependienteSiExiste(ID_1)).thenReturn(Optional.of(donacion1));
        when(gestorDonaciones.buscarDonacionIndependienteSiExiste(ID_2)).thenReturn(Optional.of(donacion2));

        consultar("query($id: UUID!) { donacion(id: $id) { id } }", Map.of("id", ID_1.toString()), null)
            .andExpect(jsonPath("$.data.donacion").value(nullValue()));
        consultar("query($id: UUID!) { donacion(id: $id) { id donante { nombre } } }", Map.of("id", ID_2.toString()), null)
            .andExpect(jsonPath("$.data.donacion.id").value(ID_2.toString()))
            .andExpect(jsonPath("$.data.donacion.donante.nombre").value(nullValue()));
    }

    /** POST /graphql. La respuesta de GraphQL es asíncrona: se espera el despacho final. */
    private ResultActions consultar(String query, Map<String, Object> variables, String token) throws Exception {
        ResultActions acciones = mvc.perform(pedido(query, variables, token));
        MvcResult resultado = acciones.andReturn();
        ResultActions fin = resultado.getRequest().isAsyncStarted() ? mvc.perform(asyncDispatch(resultado)) : acciones;
        return fin.andExpect(status().isOk());
    }

    private MockHttpServletRequestBuilder pedido(String query, Map<String, Object> variables, String token)
            throws Exception {
        Map<String, Object> cuerpo = new HashMap<>();
        cuerpo.put("query", query);
        if (variables != null) {
            cuerpo.put("variables", variables);
        }
        MockHttpServletRequestBuilder pedido = post("/graphql")
            .contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(cuerpo));
        if (token != null) {
            pedido.header("Authorization", "Bearer " + token);
        }
        return pedido;
    }

    private FiltroDonaciones filtroBuscado() {
        ArgumentCaptor<FiltroDonaciones> filtro = ArgumentCaptor.forClass(FiltroDonaciones.class);
        verify(gestorDonaciones).buscarDonacionesIndependientes(filtro.capture(), eq(0), eq(20));
        return filtro.getValue();
    }

    private FiltroDonaciones ultimoFiltroBuscado() {
        ArgumentCaptor<FiltroDonaciones> filtro = ArgumentCaptor.forClass(FiltroDonaciones.class);
        verify(gestorDonaciones, org.mockito.Mockito.atLeastOnce())
            .buscarDonacionesIndependientes(filtro.capture(), eq(0), eq(20));
        return filtro.getValue();
    }

    private static DonacionResponse respuesta(UUID id, String estado) {
        return new DonacionResponse(id, UUID.randomUUID(), DONANTE, "Ana Pérez", "Leche", "Alimentos", "Leche", 2f,
            estado, LocalDate.of(2026, 11, 1), null, null, null, null, null, null, List.of(), null);
    }

    private static EstadoDonacion estadoEnDeposito() {
        EstadoDonacion estado = mock(com.donaciones.serviciodonacionesydonantes.donaciones.models.EnDeposito.class);
        when(estado.getFechaCambio()).thenReturn(LocalDateTime.of(2026, 11, 1, 10, 0));
        return estado;
    }

    private static Asignacion asignacion() {
        PersonaJuridica persona = mock(PersonaJuridica.class, org.mockito.Mockito.RETURNS_DEEP_STUBS);
        when(persona.getRazonSocial()).thenReturn("Comedor Sol");
        when(persona.getDocumento().getDetalle()).thenReturn("30-11111111-1");
        EntidadBeneficiaria entidad = mock(EntidadBeneficiaria.class);
        when(entidad.getId()).thenReturn(ENTIDAD);
        when(entidad.getPersonaJuridica()).thenReturn(persona);
        Asignacion asignacion = mock(Asignacion.class);
        when(asignacion.getEntidad()).thenReturn(entidad);
        when(asignacion.getFecha()).thenReturn(LocalDateTime.of(2026, 11, 20, 9, 30));
        return asignacion;
    }
}
