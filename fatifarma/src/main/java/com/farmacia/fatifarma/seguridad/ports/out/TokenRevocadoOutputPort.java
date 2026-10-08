package com.farmacia.fatifarma.seguridad.ports.out;

/**
 * Puerto de salida para la revocacion de tokens de sesion.
 * Persiste los tokens invalidados para que el cierre de sesion sobreviva a un
 * reinicio de la aplicacion y sea compartido entre instancias.
 *
 * Dos ambitos: revocar un token concreto (cierre de sesion) o todos los tokens
 * de un usuario emitidos antes de un instante dado (cambio de contrasena).
 */
public interface TokenRevocadoOutputPort {

    void revocarToken(String jti, String emailUsuario, long expiraEnMs);

    void revocarTodosLosTokensDe(String emailUsuario, long expiraEnMs);

    boolean estaRevocado(String jti, String emailUsuario, long emitidoEnMs);

    void purgarExpirados();
}