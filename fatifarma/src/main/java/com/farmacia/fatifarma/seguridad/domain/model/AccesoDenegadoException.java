package com.farmacia.fatifarma.seguridad.domain.model;

/**
 * El actor autenticado no tiene permiso sobre el registro solicitado. Se distingue de
 * un error de validacion porque la respuesta debe ser 403 y no 400.
 */
public class AccesoDenegadoException extends RuntimeException {
    public AccesoDenegadoException(String mensaje) {
        super(mensaje);
    }
}