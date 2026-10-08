package com.farmacia.fatifarma.seguridad.ports.out;

/**
 * Puerto de salida para el control de fuerza bruta.
 * Gestiona el bloqueo temporal de cuentas tras N intentos fallidos de login
 * y el limite de intentos fallidos al validar un codigo de recuperacion.
 */
public interface LoginAttemptOutputPort {

    boolean isBlocked(String identifier);

    void recordFailedAttempt(String identifier);

    void recordSuccessfulAttempt(String identifier);

    long getSecondsUntilUnblock(String identifier);

    boolean isRecoveryCodeBlocked(String email);

    void recordFailedRecoveryCodeAttempt(String email);

    void recordSuccessfulRecoveryCodeAttempt(String email);

    long getRecoveryCodeSecondsUntilUnblock(String email);
}
