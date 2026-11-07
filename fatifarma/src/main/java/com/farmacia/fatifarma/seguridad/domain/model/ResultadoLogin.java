package com.farmacia.fatifarma.seguridad.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.util.Map;

/**
 * Resultado de un inicio de sesion exitoso: el token emitido mas los datos
 * publicables del usuario. El token nunca se expone al cliente: viaja en cookie.
 */
@Getter
@Builder
@AllArgsConstructor
public class ResultadoLogin {
    private final TokenEmitido emitido;
    private final Map<String, Object> datos;
}