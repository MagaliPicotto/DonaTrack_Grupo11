package com.donatrack.cliente.publico.api.dto;

/** ContactoDto. {@code tipo}: MAIL | SMS | WHATSAPP. */
public record Contacto(String tipo, String detalle, Boolean esPredeterminado) {
}
