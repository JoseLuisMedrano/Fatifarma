package com.farmacia.fatifarma.seguridad.ports.out;

/**
 * Puerto de salida para la revocacion de tokens de sesion.
 * PostgreSQL conserva las revocaciones y Redis acelera las consultas con entradas
 * compartidas entre instancias y expiracion limitada por la vida del token.
 *
 * Dos ambitos: revocar un token concreto (cierre de sesion) o todos los tokens
 * de un usuario emitidos antes de un instante dado (cambio de contrasena).
 */
public interface TokenRevocadoOutputPort {

    void revocarToken(String jti, String emailUsuario, long expiraEnMs);

    void revocarTodosLosTokensDe(String emailUsuario, long expiraEnMs);

    boolean estaRevocado(String jti, String emailUsuario, long emitidoEnMs, long expiraEnMs);

    void purgarExpirados();
}