package com.farmacia.fatifarma.venta.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

class BeanConfigTest {

    @Test
    void serializaFechaVentaComoTextoIso() throws Exception {
        var objectMapper = new BeanConfig().objectMapper();
        var fecha = LocalDateTime.of(2026, 11, 3, 21, 35, 12);

        assertEquals("\"2026-11-03T21:35:12\"", objectMapper.writeValueAsString(fecha));
    }
}
