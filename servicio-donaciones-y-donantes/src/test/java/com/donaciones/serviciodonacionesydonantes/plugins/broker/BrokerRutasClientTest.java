package com.donaciones.serviciodonacionesydonantes.plugins.broker;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.SinPermisoException;

class BrokerRutasClientTest {

    private MockRestServiceServer servidor;
    private BrokerRutasClient cliente;

    @BeforeEach
    void preparar() {
        RestTemplate rest = new RestTemplate();
        servidor = MockRestServiceServer.bindTo(rest).build();
        cliente = new BrokerRutasClient(rest);
        cliente.setUrl("http://broker/api");
    }

    @Test
    void iniciar_reenviaElTokenDelChofer() {
        servidor.expect(requestTo("http://broker/api/rutas/iniciar?patente=AB123CD&fecha=2026-12-03"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header("Authorization", "Bearer jwt-chofer"))
            .andRespond(withSuccess());

        cliente.iniciar("AB123CD", "2026-12-03", "Bearer jwt-chofer");

        servidor.verify();
    }

    @Test
    void iniciar_yaIniciadaPorOtro_esConflicto() {
        servidor.expect(requestTo("http://broker/api/rutas/iniciar?patente=AB123CD&fecha=2026-12-03"))
            .andRespond(withStatus(HttpStatus.CONFLICT).contentType(MediaType.APPLICATION_JSON)
                .body("{\"detail\":\"La ruta ya la inició otro chofer\"}"));

        assertThatThrownBy(() -> cliente.iniciar("AB123CD", "2026-12-03", "Bearer x"))
            .isInstanceOf(ConflictoException.class).hasMessage("La ruta ya la inició otro chofer");
    }

    @Test
    void iniciar_camionAjeno_esSinPermiso() {
        servidor.expect(requestTo("http://broker/api/rutas/iniciar?patente=AB123CD&fecha=2026-12-03"))
            .andRespond(withStatus(HttpStatus.FORBIDDEN));

        assertThatThrownBy(() -> cliente.iniciar("AB123CD", "2026-12-03", "Bearer x"))
            .isInstanceOf(SinPermisoException.class);
    }

    @Test
    void idsDonaciones_juntaLasDeTodasLasParadas() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        UUID c = UUID.randomUUID();
        servidor.expect(requestTo("http://broker/api/rutas/detalle?patente=AB123CD&fecha=2026-12-03"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("{\"paradas\":[{\"idsDonaciones\":[\"" + a + "\",\"" + b + "\"]},{\"idsDonaciones\":[\""
                + c + "\"]},{}]}", MediaType.APPLICATION_JSON));

        List<UUID> ids = cliente.idsDonaciones("AB123CD", "2026-12-03", "Bearer x");

        assertThat(ids).containsExactly(a, b, c);
    }
}
