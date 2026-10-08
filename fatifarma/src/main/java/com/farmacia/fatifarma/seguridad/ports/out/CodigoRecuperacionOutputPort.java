package com.farmacia.fatifarma.seguridad.ports.out;

import com.farmacia.fatifarma.seguridad.domain.model.CodigoRecuperacion;
import com.farmacia.fatifarma.seguridad.domain.model.Usuario;

import java.util.Optional;

public interface CodigoRecuperacionOutputPort {
    CodigoRecuperacion guardar(CodigoRecuperacion codigoRecuperacion);

    Optional<CodigoRecuperacion> buscarActivo(Usuario usuario, String codigo);

    /**
     * El codigo es clave natural unica: sirve para detectar que el aleatorio generado
     * ya esta en uso antes de intentar insertarlo.
     */
    boolean existeCodigo(String codigo);
}