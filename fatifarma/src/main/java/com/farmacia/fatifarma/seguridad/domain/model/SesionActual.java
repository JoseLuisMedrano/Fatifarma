package com.farmacia.fatifarma.seguridad.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

/**
 * Sesion autenticada y vigente, tal como quedo registrada durante el filtrado
 * del token. Es lo que permite revocar el token en el cierre de sesion y, con
 * usuarioId y rol, resolver sin consultar el cuerpo de la peticion quien es el
 * actor (control contra IDOR).
 */
@Getter
@Builder
@AllArgsConstructor
public class SesionActual {
    private final String jti;
    private final String emailUsuario;
    private final Long usuarioId;
    private final String rol;
    private final long expiraEnEpochMillis;
}