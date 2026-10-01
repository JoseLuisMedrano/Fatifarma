package com.farmacia.fatifarma.seguridad.ports.out;

import com.farmacia.fatifarma.seguridad.domain.model.CodigoRecuperacion;
import com.farmacia.fatifarma.seguridad.domain.model.Usuario;

import java.util.Optional;

public interface CodigoRecuperacionOutputPort {
    CodigoRecuperacion guardar(CodigoRecuperacion codigoRecuperacion);

    Optional<CodigoRecuperacion> buscarActivo(Usuario usuario, String codigo);
}