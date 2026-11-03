package com.farmacia.fatifarma.seguridad.adapters.out.security;

import com.farmacia.fatifarma.seguridad.domain.model.Actor;
import com.farmacia.fatifarma.seguridad.domain.model.SesionActual;
import com.farmacia.fatifarma.seguridad.ports.out.TokenRevocadoOutputPort;
import com.farmacia.fatifarma.seguridad.ports.out.UsuarioOutputPort;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String COOKIE_TOKEN = "fatifarma_token";
    public static final String ATRIBUTO_TOKEN = "fatifarma.tokenActual";
    public static final String ATRIBUTO_ACTOR = "fatifarma.actorActual";

    private final SecretKey secretKey;
    private final TokenRevocadoOutputPort tokenRevocadoOutputPort;
    private final UsuarioOutputPort usuarioOutputPort;

    public JwtAuthenticationFilter(
            @Value("${fatifarma.jwt.secret}") String secret,
            TokenRevocadoOutputPort tokenRevocadoOutputPort,
            UsuarioOutputPort usuarioOutputPort) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.tokenRevocadoOutputPort = tokenRevocadoOutputPort;
        this.usuarioOutputPort = usuarioOutputPort;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String token = resolverToken(request);

        if (token != null && validarToken(request, token)) {
            Claims claims = extraerClaims(token);
            // La sesion queda disponible para el controller (por ejemplo, para el logout)
            SesionActual sesion = SesionActual.builder()
                    .jti(claims.getId())
                    .emailUsuario(claims.getSubject())
                    .usuarioId(resolverUsuarioId(claims))
                    .rol(Actor.normalizarRol(claims.get("rol", String.class)))
                    .expiraEnEpochMillis(claims.getExpiration() != null ? claims.getExpiration().getTime() : 0L)
                    .build();
            request.setAttribute(ATRIBUTO_TOKEN, sesion);
            // El actor es la identidad contra la que se autoriza cada peticion
            request.setAttribute(ATRIBUTO_ACTOR, new Actor(
                    sesion.getUsuarioId(), sesion.getEmailUsuario(), sesion.getRol()));
        }

        filterChain.doFilter(request, response);
    }

    /**
     * El id de usuario viaja en el token. Para los tokens emitidos antes de que exista ese
     * claim se resuelve por correo, que es la clave natural de usuarios, para que la sesion
     * no se quede sin actor al desplegar el cambio.
     */
    private Long resolverUsuarioId(Claims claims) {
        Number uid = null;
        try {
            uid = claims.get("uid", Number.class);
        } catch (Exception e) {
            uid = null;
        }
        if (uid != null) {
            return uid.longValue();
        }
        return usuarioOutputPort.buscarPorEmail(claims.getSubject())
                .map(usuario -> usuario.getId())
                .orElse(null);
    }

    private String resolverToken(HttpServletRequest request) {
        String cookie = leerCookie(request, COOKIE_TOKEN);
        if (cookie != null && !cookie.isBlank()) {
            return cookie;
        }
        // Compatibilidad durante la transicion: se acepta tambien la cabecera Authorization
        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ")) {
            return authorization.substring(7);
        }
        return null;
    }

    private String leerCookie(HttpServletRequest request, String nombre) {
        String cabecera = request.getHeader("Cookie");
        if (cabecera == null || cabecera.isBlank()) {
            return null;
        }
        for (String parte : cabecera.split(";")) {
            String[] par = parte.trim().split("=", 2);
            if (par.length == 2 && par[0].trim().equals(nombre)) {
                return par[1].trim();
            }
        }
        return null;
    }

    private boolean validarToken(HttpServletRequest request, String token) {
        try {
            Claims claims = extraerClaims(token);

            Date ahora = new Date();
            if (claims.getExpiration() == null || claims.getExpiration().before(ahora)) {
                return false;
            }

            // Sesion cerrada o contrasena cambiada: el token queda invalidado aunque no expire
            long emitidoEn = claims.getIssuedAt() != null ? claims.getIssuedAt().getTime() : 0L;
            long expiraEn = claims.getExpiration().getTime();
            if (tokenRevocadoOutputPort.estaRevocado(claims.getId(), claims.getSubject(), emitidoEn, expiraEn)) {
                return false;
            }

            String rol = claims.get("rol", String.class);
            if (rol == null) {
                return false;
            }

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(claims.getSubject(), null, List.of(() -> rol));
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private Claims extraerClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}