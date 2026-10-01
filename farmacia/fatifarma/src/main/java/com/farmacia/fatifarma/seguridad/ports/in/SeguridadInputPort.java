package com.farmacia.fatifarma.seguridad.ports.in;

import com.farmacia.fatifarma.seguridad.domain.model.Usuario;

import java.util.HashMap;
import java.util.Map;

public interface SeguridadInputPort {
    Usuario registrarUsuario(Usuario usuario);
    String login(String email, String password);

    default Map<String, Object> loginConDatos(String email, String password) {
        Map<String, Object> respuesta = new HashMap<>();
        respuesta.put("token", login(email, password));
        return respuesta;
    }

    String generarCodigoRecuperacion(String email);

    void restablecerContrasena(String email, String codigo, String nuevaContrasena);
}
