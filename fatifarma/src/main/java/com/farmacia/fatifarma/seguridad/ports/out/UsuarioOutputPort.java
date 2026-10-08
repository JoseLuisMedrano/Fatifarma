package com.farmacia.fatifarma.seguridad.ports.out;

import com.farmacia.fatifarma.seguridad.domain.model.Usuario;

import java.util.Optional;

public interface UsuarioOutputPort {
    Usuario guardar(Usuario usuario);
    Optional<Usuario> buscarPorEmail(String email);
    boolean existePorEmail(String email);
}
