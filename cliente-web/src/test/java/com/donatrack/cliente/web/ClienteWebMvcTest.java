package com.donatrack.cliente.web;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.thymeleaf.ThymeleafAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {HomeController.class, EjemploController.class})
@Import(ThymeleafAutoConfiguration.class)
class ClienteWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void inicioResponde200() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("DonaTrack")))
                .andExpect(content().string(containsString("APIs REST")));
    }

    @Test
    void ejemploMuestraFilaFija() throws Exception {
        mockMvc.perform(get("/ejemplo"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("datos fijos")))
                .andExpect(content().string(containsString("Ana Pérez")))
                .andExpect(content().string(containsString("Comedor Norte")));
    }

}
