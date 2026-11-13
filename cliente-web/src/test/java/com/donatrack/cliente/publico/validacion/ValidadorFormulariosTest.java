package com.donatrack.cliente.publico.validacion;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.donatrack.cliente.publico.formularios.LoginForm;
import com.donatrack.cliente.publico.formularios.RecuperarForm;

class ValidadorFormulariosTest {

    @Test
    void loginPideCorreoValidoYContrasena() {
        LoginForm form = new LoginForm();
        form.setEmail("sin-arroba");
        assertThat(ValidadorFormularios.validarLogin(form)).containsOnlyKeys("email", "contrasena");
    }

    @Test
    void loginCompletoNoTieneErrores() {
        LoginForm form = new LoginForm();
        form.setEmail("ana.perez@mail.com");
        form.setContrasena("cualquiera");
        assertThat(ValidadorFormularios.validarLogin(form)).isEmpty();
    }

    @Test
    void recuperacionPideUnCorreoValido() {
        RecuperarForm form = new RecuperarForm();
        assertThat(ValidadorFormularios.validarRecuperacion(form)).containsEntry("email", "Ingresá el correo de tu cuenta.");
        form.setEmail("mal");
        assertThat(ValidadorFormularios.validarRecuperacion(form)).containsKey("email");
    }

}
