package com.donatrack.autenticacion.registro.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.donatrack.autenticacion.excepciones.ConflictoException;
import com.donatrack.autenticacion.usuario.dominio.Rol;
import com.donatrack.autenticacion.usuario.service.GestorUsuarios;

@WebMvcTest(RegistroController.class)
class RegistroControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private GestorUsuarios gestorUsuarios;

    @Test
    void registrarDonante_201ConElIdDeKeycloak() throws Exception {
        when(gestorUsuarios.crear(any(), eq(Rol.DONANTE))).thenReturn("id-1");

        mvc.perform(post("/registro").contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"lucia@example.com","contrasena":"UnaClave123","tipo":"DONANTE","nombre":"Lucía"}
                """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.idUsuario").value("id-1"))
            .andExpect(jsonPath("$.rol").value("DONANTE"));
    }

    @Test
    void registrarComoAdmin_400() throws Exception {
        mvc.perform(post("/registro").contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"yo@example.com","contrasena":"UnaClave123","tipo":"ADMIN"}
                """))
            .andExpect(status().isBadRequest());
        verify(gestorUsuarios, never()).crear(any(), any());
    }

    @Test
    void datosInvalidos_400() throws Exception {
        mvc.perform(post("/registro").contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"no-es-mail","contrasena":"corta","tipo":"DONANTE"}
                """))
            .andExpect(status().isBadRequest());
    }

    @Test
    void emailRepetido_409() throws Exception {
        when(gestorUsuarios.crear(any(), any())).thenThrow(new ConflictoException("Ya existe"));

        mvc.perform(post("/registro").contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"lucia@example.com","contrasena":"UnaClave123","tipo":"ENTIDAD_BENEFICIARIA"}
                """))
            .andExpect(status().isConflict());
    }
}
