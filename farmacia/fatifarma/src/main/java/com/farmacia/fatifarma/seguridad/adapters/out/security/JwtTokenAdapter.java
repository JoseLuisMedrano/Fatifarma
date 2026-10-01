package com.farmacia.fatifarma.seguridad.adapters.out.security;

import com.farmacia.fatifarma.seguridad.domain.model.Usuario;
import com.farmacia.fatifarma.seguridad.ports.out.TokenOutputPort;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
public class JwtTokenAdapter implements TokenOutputPort {

    private static final String SECRET_KEY = "FatiFarmaCentralSecureKeyForUniversityProjectMonolithHexagonal";

    @Override
    public String generarToken(Usuario usuario) {
        if (usuario == null || usuario.getNombre() == null || usuario.getRol() == null) {
            throw new IllegalArgumentException("Error al generar el token: Los datos esenciales del usuario están incompletos.");
        }
        Map<String, Object> claims = new HashMap<>();
        claims.put("nombre", usuario.getNombre());
        claims.put("rol", "ROLE_" + usuario.getRol().getNombrerol());

        String tokenMapeado="JWT_SECURE_ZONE." + usuario.getEmail() + "." + claims.get("rol");
        return tokenMapeado;
    }
}
