package com.donaciones.serviciodonacionesydonantes.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.donaciones.serviciodonacionesydonantes.services.DonanteService;

@RestController
@RequestMapping("/donantes")

public class DonanteController {

    private final DonanteService donanteService;
    @Autowired
    //private DonanteRepository donanteRepository;
    
    public DonanteController(){
        this.donanteService = new DonanteService();
    }

    @GetMapping("/{id}")
    public ResponseEntity<DonanteService> getDonanteById(@PathVariable int id) {
        DonanteService donante = donanteService.getDonanteById(id);
        if (donante != null) {
            return ResponseEntity.ok(donante);
        } else {
            return ResponseEntity.notFound().build();
        }
    }
}
