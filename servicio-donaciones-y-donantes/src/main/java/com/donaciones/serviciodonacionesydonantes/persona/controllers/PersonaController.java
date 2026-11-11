package com.donaciones.serviciodonacionesydonantes.persona.controllers;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.donaciones.serviciodonacionesydonantes.persona.dto.PersonaActualResponse;
import com.donaciones.serviciodonacionesydonantes.persona.services.PersonaActualService;

/** La persona del usuario logueado. Sirve para donantes, entidades y administradores. */
@RestController
@RequestMapping("/personas")
public class PersonaController {

    private final PersonaActualService personaActualService;

    public PersonaController(PersonaActualService personaActualService) {
        this.personaActualService = personaActualService;
    }

    @GetMapping("/actual")
    public PersonaActualResponse actual() {
        return personaActualService.actual();
    }
}
