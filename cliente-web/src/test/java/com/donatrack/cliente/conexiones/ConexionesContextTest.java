package com.donatrack.cliente.conexiones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import com.donatrack.cliente.conexiones.errores.MensajesError;
import com.donatrack.cliente.conexiones.errores.ConexionException;

// Sin URL de autenticación: la app tiene que arrancar igual y avisar "no configurado" al usarla.
@SpringBootTest(properties = "app.autenticacion.url=")
class ConexionesContextTest {

    @Autowired
    private ConexionDonaciones donaciones;
    @Autowired
    private ConexionIncentivos incentivos;
    @Autowired
    private ConexionBroker broker;
    @Autowired
    private ConexionAutenticacion autenticacion;

    @Test
    void losCuatroClientesExisten() {
        assertNotNull(donaciones);
        assertNotNull(incentivos);
        assertNotNull(broker);
        assertNotNull(autenticacion);
    }

    @Test
    void autenticacionSinUrlLanzaNoConfiguradoSinRomperElArranque() {
        ConexionException e = assertThrows(ConexionException.class,
                () -> autenticacion.getRequest("/x", Map.of(), String.class));

        assertEquals(MensajesError.noConfigurado("autenticación"), e.getMessage());
    }

}
