package com.donatrack.cliente.publico.api.dto;

/** DocumentoDto. {@code tipo}: DNI | CUIT | PASAPORTE. */
public record Documento(String tipo, String detalle) {
}
