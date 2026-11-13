package com.donatrack.cliente.publico.validacion;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.donatrack.cliente.publico.formularios.LoginForm;
import com.donatrack.cliente.publico.formularios.RegistroEntidadForm;
import com.donatrack.cliente.publico.formularios.RegistroHumanoForm;

class ValidadorFormulariosTest {

    @Test
    void loginPideCorreoValidoYContrasena() {
        LoginForm form = new LoginForm();
        form.setEmail("sin-arroba");
        assertThat(ValidadorFormularios.validarLogin(form)).containsOnlyKeys("email", "contrasena");
    }

    @Test
    void dniAceptaSieteUOchoDigitosYPasaporteAlfanumerico() {
        RegistroHumanoForm form = new RegistroHumanoForm();
        form.setNumeroDocumento("1234567");
        assertThat(ValidadorFormularios.validarHumano(form)).doesNotContainKey("numeroDocumento");
        form.setNumeroDocumento("123456789");
        assertThat(ValidadorFormularios.validarHumano(form)).containsKey("numeroDocumento");
        form.setTipoDocumento("PASAPORTE");
        form.setNumeroDocumento("AAB123456");
        assertThat(ValidadorFormularios.validarHumano(form)).doesNotContainKey("numeroDocumento");
    }

    @Test
    void mayorDeEdadSeCumpleElDiaDelCumpleanos() {
        RegistroHumanoForm form = new RegistroHumanoForm();
        form.setFechaNacimiento(LocalDate.now().minusYears(18).toString());
        assertThat(ValidadorFormularios.validarHumano(form)).doesNotContainKey("fechaNacimiento");
        form.setFechaNacimiento(LocalDate.now().minusYears(18).plusDays(1).toString());
        assertThat(ValidadorFormularios.validarHumano(form)).containsKey("fechaNacimiento");
        form.setFechaNacimiento("31/12/1990");
        assertThat(ValidadorFormularios.validarHumano(form)).containsEntry("fechaNacimiento", "Ingresá una fecha válida (día, mes y año).");
    }

    @Test
    void medioPreferidoTieneQueEstarCargado() {
        RegistroHumanoForm form = new RegistroHumanoForm();
        form.getContacto().setPreferido("WHATSAPP");
        assertThat(ValidadorFormularios.validarHumano(form))
                .containsEntry("contacto.preferido", "El medio preferido tiene que ser uno de los que cargaste.");
        form.getContacto().setWhatsapp("+54 9 11 5555-1234");
        assertThat(ValidadorFormularios.validarHumano(form)).doesNotContainKey("contacto.preferido");
    }

    @Test
    void entidadExigeCuitConGuionesTelefonoYUnRepresentante() {
        RegistroEntidadForm form = new RegistroEntidadForm();
        form.setCuit("30-71234567-1");
        assertThat(ValidadorFormularios.validarEntidad(form))
                .doesNotContainKey("cuit")
                .doesNotContainKey("tipoJuridico")
                .containsKeys("contacto.telefono", "representantes[0].nombre", "representantes[0].email");
        form.setCuit("30712345671");
        assertThat(ValidadorFormularios.validarEntidad(form)).containsKey("cuit");
    }

    @Test
    void elOrdenDeLosErroresSigueElDelFormulario() {
        assertThat(ValidadorFormularios.validarEntidad(new RegistroEntidadForm()).keySet())
                .startsWith("razonSocial", "rubro", "cuit", "direccion.calle")
                .endsWith("contrasena", "confirmacion", "aceptaTerminos");
    }

}
