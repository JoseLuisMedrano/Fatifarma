package com.farmacia.fatifarma.seguridad.adapters.out.security;

import com.farmacia.fatifarma.seguridad.domain.model.TokenEmitido;
import com.farmacia.fatifarma.seguridad.domain.model.Usuario;
import com.farmacia.fatifarma.seguridad.ports.out.TokenOutputPort;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtTokenAdapter implements TokenOutputPort {

    private final SecretKey secretKey;
    private final long expirationMs;

    public JwtTokenAdapter(
            @Value("${fatifarma.jwt.secret}") String secret,
            @Value("${fatifarma.jwt.expiration-ms}") long expirationMs) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
    }

@Override
    public TokenEmitido generarToken(Usuario usuario) {
        if (usuario == null || usuario.getEmail() == null || usuario.getNombre() == null || usuario.getRol() == null) {
            throw new IllegalArgumentException("Error al generar el token: Los datos esenciales del usuario estÃ¡n incompletos.");
        }
        if (usuario.getId() == null) {
            throw new IllegalArgumentException("Error al generar el token: El usuario no tiene id.");
        }
        Date ahora = new Date();
        Date expiracion = new Date(ahora.getTime() + expirationMs);

        // Identificador unico del token: permite revocar una sesion concreta
        String jti = UUID.randomUUID().toString();

        String token = Jwts.builder()
                .id(jti)
                .subject(usuario.getEmail())
                .claim("nombre", usuario.getNombre())
                .claim("rol", "ROLE_" + usuario.getRol().getNombrerol())
                // El id viaja en el token para que cada peticion sepa quien es su actor sin
                // depender de lo que envie el cliente (control contra IDOR)
                .claim("uid", usuario.getId())
                .issuedAt(ahora)
                .expiration(expiracion)
                .signWith(secretKey, Jwts.SIG.HS256)
                .compact();

        return TokenEmitido.builder()
                .token(token)
                .jti(jti)
                .expiraEnEpochMillis(expiracion.getTime())
                .build();
    }
}