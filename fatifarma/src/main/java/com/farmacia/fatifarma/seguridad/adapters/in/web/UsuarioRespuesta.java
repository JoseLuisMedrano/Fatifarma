package com.farmacia.fatifarma.seguridad.adapters.in.web;

import com.farmacia.fatifarma.seguridad.domain.model.Usuario;

public record UsuarioRespuesta(Long id, String nombre, String email, String rol) {
    public static UsuarioRespuesta desde(Usuario usuario) {
        return new UsuarioRespuesta(
                usuario.getId(),
                usuario.getNombre(),
                usuario.getEmail(),
                usuario.getRol().getNombrerol());
    }
}
