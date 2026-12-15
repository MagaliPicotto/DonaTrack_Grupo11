package com.donaciones.serviciodonacionesydonantes.plugins.broker;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.ServicioExternoException;
import com.donaciones.serviciodonacionesydonantes.plugins.InterceptorTokenInterno;

class BrokerLogisticaClientNoRecibidaTest {

    private MockRestServiceServer servidor;
    private BrokerLogisticaClient cliente;

    @BeforeEach
    void preparar() {
        cliente = new BrokerLogisticaClient(mock(InterceptorTokenInterno.class));
        RestTemplate rest = (RestTemplate) ReflectionTestUtils.getField(cliente, "restTemplate");
        rest.getInterceptors().clear();
        servidor = MockRestServiceServer.bindTo(rest).build();
        ReflectionTestUtils.setField(cliente, "url", "http://broker/api");
    }

    @Test
    void marcarNoRecibida_ok() {
        servidor.expect(requestTo("http://broker/api/entregas/e1/no-recibida")).andExpect(method(HttpMethod.POST))
            .andRespond(withSuccess());

        cliente.marcarNoRecibida("e1");

        servidor.verify();
    }

    @Test
    void marcarNoRecibida_elCamionTodaviaNoPaso_esConflictoConElMensajeDeLogistica() {
        servidor.expect(requestTo("http://broker/api/entregas/e1/no-recibida"))
            .andRespond(withStatus(HttpStatus.CONFLICT).contentType(MediaType.TEXT_PLAIN)
                .body("El camión todavía no pasó por esta entidad."));

        assertThatThrownBy(() -> cliente.marcarNoRecibida("e1"))
            .isInstanceOf(ConflictoException.class).hasMessage("El camión todavía no pasó por esta entidad.");
    }

    @Test
    void marcarNoRecibida_logisticaCaida_esFallaDelServicio() {
        servidor.expect(requestTo("http://broker/api/entregas/e1/no-recibida"))
            .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThatThrownBy(() -> cliente.marcarNoRecibida("e1")).isInstanceOf(ServicioExternoException.class);
    }
}
