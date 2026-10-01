package com.farmacia.fatifarma.seguridad.ports.out;

import com.farmacia.fatifarma.seguridad.domain.model.Usuario;

public interface TokenOutputPort {
    String generarToken(Usuario usuario);
}
