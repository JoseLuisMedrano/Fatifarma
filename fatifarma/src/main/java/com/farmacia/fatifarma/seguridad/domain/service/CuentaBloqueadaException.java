package com.farmacia.fatifarma.seguridad.domain.service;

/**
 * Senal de dominio que indica que una cuenta o un flujo de recuperacion
 * alcanzo el limite de intentos fallidos y quedo bloqueado temporalmente.
 * Extiende IllegalArgumentException para no romper los manejadores existentes.
 */
public class CuentaBloqueadaException extends IllegalArgumentException {

    private final long segundosRestantes;

    public CuentaBloqueadaException(String mensaje, long segundosRestantes) {
        super(mensaje);
        this.segundosRestantes = Math.max(segundosRestantes, 0);
    }

    public long getSegundosRestantes() {
        return segundosRestantes;
    }
}
