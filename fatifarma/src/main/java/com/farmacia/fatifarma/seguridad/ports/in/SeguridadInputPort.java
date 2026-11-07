package com.farmacia.fatifarma.seguridad.ports.in;

import com.farmacia.fatifarma.seguridad.domain.model.ResultadoLogin;
import com.farmacia.fatifarma.seguridad.domain.model.Actor;
import com.farmacia.fatifarma.seguridad.domain.model.Usuario;

import java.util.List;

public interface SeguridadInputPort {
    Usuario registrarUsuario(Usuario usuario);
    List<Usuario> listarUsuarios(Actor actor);
    Usuario cambiarRol(Actor actor, Long usuarioId, String rol);
    ResultadoLogin login(String email, String password);

    String generarCodigoRecuperacion(String email);

    void restablecerContrasena(String email, String codigo, String nuevaContrasena);

    void cerrarSesion(String jti, String emailUsuario, long expiraEnMs);
}