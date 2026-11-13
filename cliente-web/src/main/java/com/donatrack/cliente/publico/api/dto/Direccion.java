package com.donatrack.cliente.publico.api.dto;

/** DireccionDto (donaciones). */
public record Direccion(String calle, Integer numero, String ciudad, String provincia, String pais,
                        String departamento, String codigoPostal) {
}
