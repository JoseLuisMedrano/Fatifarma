package com.farmacia.fatifarma.seguridad.domain.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Identidad de quien esta ejecutando la peticion. Es la base del control contra IDOR:
 * ningun caso de uso puede fiarse del id o del rol que envies el cliente, siempre
 * se resuelve contra estos valores, que salen del token validado.
 */
@Getter
@AllArgsConstructor
public class Actor {

    private final Long usuarioId;
    private final String email;
    private final String rol;

    public static final String ROL_PROPIETARIO = "PROPIETARIO";
    public static final String ROL_FARMACEUTICO = "FARMACEUTICO";
    public static final String ROL_TECNICA = "TECNICA";

    /**
     * El JWT puede traer el rol con prefijo (ROLE_PROPIETARIO) o sin el (PROPIETARIO),
     * segun de donde se haya leido la autoridad.
     */
    public static String normalizarRol(String rol) {
        if (rol == null || rol.isBlank()) {
            return null;
        }
        String limpio = rol.trim().toUpperCase();
        return limpio.startsWith("ROLE_") ? limpio.substring("ROLE_".length()) : limpio;
    }

    public boolean esPropietario() {
        return ROL_PROPIETARIO.equals(normalizarRol(rol));
    }

    public boolean esDueñoDe(Long usuarioIdDueño) {
        return usuarioId != null && usuarioIdDueño != null && usuarioId.equals(usuarioIdDueño);
    }
}