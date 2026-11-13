package com.donatrack.cliente.publico;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.donatrack.cliente.publico.vista.Toast;

class RegistroTest extends PublicoMvcTestBase {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void elegirTipoOfreceLosTresRegistrosYGoogle() throws Exception {
        mockMvc.perform(get("/registro"))
                .andExpect(content().string(containsString("href=\"/registro/donante-humano\"")))
                .andExpect(content().string(containsString("href=\"/registro/donante-juridico\"")))
                .andExpect(content().string(containsString("href=\"/registro/entidad\"")))
                .andExpect(content().string(containsString("Registrarme con Google")))
                .andExpect(content().string(containsString("¿Ya tenés cuenta?")));
    }

    @Test
    void formulariosUsanStepperYFilasDeRepresentantes() throws Exception {
        mockMvc.perform(get("/registro/donante-humano"))
                .andExpect(content().string(containsString("dt-stepper")))
                .andExpect(content().string(containsString("novalidate")))
                .andExpect(content().string(containsString("value=\"Argentina\"")));
        mockMvc.perform(get("/registro/donante-juridico"))
                .andExpect(content().string(containsString("name=\"representantes[0].fechaNacimiento\"")))
                .andExpect(content().string(containsString("id=\"plantilla-representante\"")))
                .andExpect(content().string(containsString("name=\"representantes[NUEVO].nombre\"")))
                .andExpect(content().string(containsString("id=\"agregar-representante\"")));
        mockMvc.perform(get("/registro/entidad"))
                .andExpect(content().string(containsString("Tu solicitud queda pendiente hasta que una persona administradora valide la entidad")))
                .andExpect(content().string(containsString("<option value=\"ONG\" selected=\"selected\">ONG</option>")));
    }

    // ------------------------------------------------------------- persona humana

    @Test
    void registroHumanoInvalidoMuestraResumenYErroresInline() throws Exception {
        mockMvc.perform(post("/registro/donante-humano")
                        .param("numeroDocumento", "12.345")
                        .param("contrasena", "corta")
                        .param("confirmacion", "otra"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"resumen-errores\"")))
                .andExpect(content().string(containsString("role=\"alert\"")))
                .andExpect(content().string(containsString("href=\"#nombre\"")))
                .andExpect(content().string(containsString("href=\"#direccion-calle\"")))
                .andExpect(content().string(containsString("aria-invalid=\"true\"")))
                .andExpect(content().string(containsString("aria-describedby=\"numeroDocumento-error\"")))
                .andExpect(content().string(containsString("El DNI tiene que tener 7 u 8 dígitos, sin puntos.")))
                .andExpect(content().string(containsString("La contraseña tiene que tener al menos 8 caracteres.")))
                .andExpect(content().string(containsString("Para crear la cuenta tenés que aceptar los términos")))
                .andExpect(content().string(not(containsString("value=\"corta\""))));
    }

    @Test
    void registroHumanoMenorDeEdadNoPasa() throws Exception {
        mockMvc.perform(humanoValido(java.time.LocalDate.now().minusYears(17).toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Para registrarte tenés que ser mayor de 18 años.")));
    }

    @Test
    void registroHumanoValidoRedirigeAlLogin() throws Exception {
        mockMvc.perform(humanoValido())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute(Toast.ATRIBUTO, Toast.exito("¡Listo! Creamos tu cuenta. Ya podés iniciar sesión")));
    }

    // ------------------------------------------------------------- persona jurídica

    @Test
    void registroJuridicoInvalidoMuestraResumenYErroresInline() throws Exception {
        mockMvc.perform(post("/registro/donante-juridico").param("cuit", "30123456789"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"resumen-errores\"")))
                .andExpect(content().string(containsString("Ingresá el CUIT con el formato XX-XXXXXXXX-X.")))
                .andExpect(content().string(containsString("href=\"#representantes-0-nombre\"")))
                .andExpect(content().string(containsString("aria-invalid=\"true\"")));
    }

    @Test
    void registroJuridicoValidoConDosRepresentantesRedirigeAlLogin() throws Exception {
        mockMvc.perform(organizacionValida(post("/registro/donante-juridico"), "EMPRESA")
                        .param("representantes[0].apellido", "Gómez")
                        .param("representantes[0].fechaNacimiento", "1985-03-02")
                        .param("representantes[0].genero", "FEMENINO")
                        .param("representantes[1].nombre", "Pablo")
                        .param("representantes[1].apellido", "Ruiz")
                        .param("representantes[1].fechaNacimiento", "1979-11-20")
                        .param("representantes[1].email", "pablo.ruiz@alimentosdelsur.com.ar"))
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute(Toast.ATRIBUTO, Toast.exito("¡Listo! Creamos tu cuenta. Ya podés iniciar sesión")));
    }

    @Test
    void registroJuridicoConIndicesSalteadosSeCompacta() throws Exception {
        // Sin JS, quitar una fila puede dejar un hueco: representantes[0] vacío y representantes[2] cargado.
        mockMvc.perform(organizacionValida(post("/registro/donante-juridico"), "ONG")
                        .param("representantes[0].apellido", "Gómez")
                        .param("representantes[0].fechaNacimiento", "1985-03-02")
                        .param("representantes[2].nombre", "Pablo"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"representantes[1].nombre\"")))
                .andExpect(content().string(not(containsString("name=\"representantes[2].nombre\""))))
                .andExpect(content().string(containsString("Ingresá el apellido de la persona representante 2.")));
    }

    // ------------------------------------------------------------- entidad

    @Test
    void registroEntidadInvalidoPideTelefonoYRepresentantes() throws Exception {
        mockMvc.perform(post("/registro/entidad"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"resumen-errores\"")))
                .andExpect(content().string(containsString("Ingresá un teléfono de contacto.")))
                .andExpect(content().string(containsString("Ingresá el nombre de la persona representante 1.")))
                .andExpect(content().string(containsString("aria-invalid=\"true\"")));
    }

    @Test
    void registroEntidadValidoQuedaPendienteYRedirigeAlLogin() throws Exception {
        mockMvc.perform(organizacionValida(post("/registro/entidad"), "ONG")
                        .param("contacto.telefono", "+54 11 4444-5678"))
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute(Toast.ATRIBUTO, Toast.exito("¡Listo! Recibimos la solicitud de la entidad. "
                        + "Queda pendiente hasta que una persona administradora la valide; te avisaremos por correo")));
    }

    // ------------------------------------------------------------- datos

    private static MockHttpServletRequestBuilder humanoValido() {
        return humanoValido("1990-05-10");
    }

    private static MockHttpServletRequestBuilder humanoValido(String fechaNacimiento) {
        return conDireccionYCuenta(post("/registro/donante-humano"))
                .param("nombre", "Juan")
                .param("apellido", "Pérez")
                .param("fechaNacimiento", fechaNacimiento)
                .param("genero", "MASCULINO")
                .param("tipoDocumento", "DNI")
                .param("numeroDocumento", "12345678")
                .param("contacto.email", "juan.perez@mail.com")
                .param("contacto.preferido", "MAIL");
    }

    private static MockHttpServletRequestBuilder organizacionValida(MockHttpServletRequestBuilder request, String tipo) {
        return conDireccionYCuenta(request)
                .param("razonSocial", "Alimentos del Sur S.A.")
                .param("tipoJuridico", tipo)
                .param("rubro", "Alimentación")
                .param("cuit", "30-71234567-1")
                .param("contacto.email", "contacto@alimentosdelsur.com.ar")
                .param("contacto.preferido", "MAIL")
                .param("representantes[0].nombre", "Laura")
                .param("representantes[0].email", "laura.gomez@alimentosdelsur.com.ar");
    }

    private static MockHttpServletRequestBuilder conDireccionYCuenta(MockHttpServletRequestBuilder request) {
        return request
                .param("direccion.calle", "Av. Corrientes")
                .param("direccion.numero", "1234")
                .param("direccion.ciudad", "CABA")
                .param("direccion.provincia", "Ciudad Autónoma de Buenos Aires")
                .param("direccion.codigoPostal", "C1043")
                .param("direccion.pais", "Argentina")
                .param("contrasena", "donatrack2026")
                .param("confirmacion", "donatrack2026")
                .param("aceptaTerminos", "true");
    }

}
