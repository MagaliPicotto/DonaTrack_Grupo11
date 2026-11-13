package com.donatrack.cliente.publico;

import org.springframework.boot.autoconfigure.thymeleaf.ThymeleafAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;

import com.donatrack.cliente.publico.api.mock.AccesoApiMock;
import com.donatrack.cliente.publico.api.mock.DonacionesPublicasApiMock;
import com.donatrack.cliente.publico.api.mock.EntidadesPublicasApiMock;
import com.donatrack.cliente.publico.api.mock.RankingPublicoApiMock;
import com.donatrack.cliente.publico.api.mock.RegistroApiMock;
import com.donatrack.cliente.publico.web.AccesoController;
import com.donatrack.cliente.publico.web.EntidadesController;
import com.donatrack.cliente.publico.web.PaginasPublicasController;
import com.donatrack.cliente.publico.web.RegistroController;
import com.donatrack.cliente.publico.web.SsoDemoController;
import com.donatrack.cliente.web.InicioController;

/** Slice MVC del área pública: sus controllers, la landing, Thymeleaf y los mocks de las APIs. */
@WebMvcTest(controllers = {InicioController.class, PaginasPublicasController.class, EntidadesController.class,
        AccesoController.class, RegistroController.class, SsoDemoController.class})
@Import({ThymeleafAutoConfiguration.class, DonacionesPublicasApiMock.class, EntidadesPublicasApiMock.class,
        RankingPublicoApiMock.class, RegistroApiMock.class, AccesoApiMock.class})
abstract class PublicoMvcTestBase {

    static final String ESCUELA_RURAL = "6f1c2a10-1d4e-4c51-9a10-000000000010";

    /** Cantidad de apariciones de un texto (para verificar, por ejemplo, un único h1). */
    static int ocurrencias(String texto, String buscado) {
        int cantidad = 0;
        for (int i = texto.indexOf(buscado); i >= 0; i = texto.indexOf(buscado, i + buscado.length())) {
            cantidad++;
        }
        return cantidad;
    }

}
