package com.donatrack.cliente.conexiones;

import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import com.donatrack.cliente.conexiones.errores.ConexionException;

/** Controller solo para pruebas: cada método muestra una forma de usar una {@link Conexion} desde una vista. */
@Controller
@RequestMapping("/prueba")
class ControladorDePrueba {

    /** Lo asigna cada test antes de llamar. */
    static ConexionDePrueba conexion;

    /** El controller captura el error y muestra la vista igual: el aviso ya quedó registrado. */
    @GetMapping("/render")
    String render() {
        llamar("/entidades/5");
        return "prueba-conexion";
    }

    @GetMapping("/doble")
    String doble() {
        llamar("/entidades/5");
        llamar("/entidades/6");
        return "prueba-conexion";
    }

    @PostMapping("/redirect")
    String redirigir() {
        llamar("/entidades/5");
        return "redirect:/prueba/limpia";
    }

    @GetMapping("/limpia")
    String limpia() {
        return "prueba-conexion";
    }

    /** No captura nada: lo resuelve {@link com.donatrack.cliente.conexiones.errores.ConexionExceptionHandler}. */
    @GetMapping("/sin-capturar")
    String sinCapturar() {
        throw new ConexionException("prueba", 500, "Falló el servicio de prueba", null);
    }

    @PostMapping("/sin-capturar")
    String sinCapturarPost() {
        throw new ConexionException("prueba", 500, "Falló el servicio de prueba", null);
    }

    /** Igual que el anterior pero con una llamada real y sin aviso automático. */
    @GetMapping("/sin-capturar-sin-aviso")
    String sinCapturarSinAviso() {
        conexion.sinAviso().getRequest("/entidades/5", Map.of(), EntidadDto.class);
        return "prueba-conexion";
    }

    private void llamar(String ruta) {
        try {
            conexion.getRequest(ruta, Map.of(), EntidadDto.class);
        } catch (ConexionException e) {
            // Se sigue con datos vacíos: el aviso ya quedó registrado por la conexión.
        }
    }

}
