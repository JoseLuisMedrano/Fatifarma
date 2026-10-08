package com.farmacia.fatifarma.seguridad.adapters.in.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * Manejo global de errores de integridad. Una clave duplicada o una referencia inexistente
 * son entradas invalidas: se responden con 409 y un mensaje propio, nunca con el mensaje
 * de MySQL que se filtraba dentro del 500.
 */
@RestControllerAdvice
public class ManejoErroresGlobales {

    private static final Logger LOG = LoggerFactory.getLogger(ManejoErroresGlobales.class);

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> integridadViolada(DataIntegrityViolationException e) {
        LOG.warn("Peticion rechazada por una regla de integridad: {}", e.getMostSpecificCause().getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("error", "El registro ya existe o referencia un dato que no está registrado."));
    }
}