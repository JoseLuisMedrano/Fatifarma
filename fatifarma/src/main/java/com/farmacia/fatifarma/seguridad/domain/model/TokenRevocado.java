package com.farmacia.fatifarma.seguridad.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * Registro de un token (jti) que dejo de ser valido, ya sea por cierre de
 * sesion o por cambio de contrasena.
 */
@Getter
@Builder
@AllArgsConstructor
public class TokenRevocado {
    private final Long id;
    private final String jti;
    private final String emailUsuario;
    private final LocalDateTime expiraEn;
    private final LocalDateTime revocadoEn;
}