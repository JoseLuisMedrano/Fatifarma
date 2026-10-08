package com.farmacia.fatifarma.seguridad.ports.in;

import com.farmacia.fatifarma.seguridad.domain.model.ResultadoLogin;
import com.farmacia.fatifarma.seguridad.domain.model.Usuario;

public interface SeguridadInputPort {
    Usuario registrarUsuario(Usuario usuario);
    ResultadoLogin login(String email, String password);

    String generarCodigoRecuperacion(String email);

    void restablecerContrasena(String email, String codigo, String nuevaContrasena);

    void cerrarSesion(String jti, String emailUsuario, long expiraEnMs);
}