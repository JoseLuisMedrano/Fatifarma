package com.farmacia.fatifarma.seguridad.ports.out;

import com.farmacia.fatifarma.seguridad.domain.model.Usuario;

import java.util.List;
import java.util.Optional;

public interface UsuarioOutputPort {
    Usuario guardar(Usuario usuario);
    Optional<Usuario> buscarPorEmail(String email);
    Optional<Usuario> buscarPorId(Long id);
    boolean existePorEmail(String email);
    long contarUsuarios();
    long contarPorRol(String rol);
    void bloquearGestionUsuarios();
    List<Usuario> listarTodos();
}
