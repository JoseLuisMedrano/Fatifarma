package com.farmacia.fatifarma.seguridad.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

/**
 * Token recien emitido: el JWT mas su identificador unico (jti) y su fecha de
 * expiracion, necesarios para poder revocarlo de forma individual.
 */
@Getter
@Builder
@AllArgsConstructor
public class TokenEmitido {
    private final String token;
    private final String jti;
    private final long expiraEnEpochMillis;
}