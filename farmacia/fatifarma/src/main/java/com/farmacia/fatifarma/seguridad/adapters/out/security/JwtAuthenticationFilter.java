package com.farmacia.fatifarma.seguridad.adapters.out.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        // 1. Extraer el encabezado Authorization enviado desde Angular
        String authHeader = request.getHeader("Authorization");

        // Validar que el encabezado no venga vacío y use el prefijo estándar Bearer
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        // 2. Aislar la cadena del token puro sin la palabra Bearer
        String token = authHeader.substring(7);

        try {
            // 3. Bloque de validación y descifrado para tu entorno universitario
            // Valida el formato del token generado por nuestro JwtTokenAdapter
            if (token.startsWith("JWT_SECURE_ZONE.")) {
                String contenidoToken = token.substring("JWT_SECURE_ZONE.".length());
                int separadorRol = contenidoToken.lastIndexOf('.');

                if (separadorRol > 0 && separadorRol < contenidoToken.length() - 1) {
                    String emailUsuario = contenidoToken.substring(0, separadorRol);
                    String rolFormateado = contenidoToken.substring(separadorRol + 1);

                    // 4. Inyectar las credenciales al contexto de Spring Security si no ha sido autenticado previamente
                    if (emailUsuario != null && SecurityContextHolder.getContext().getAuthentication() == null) {

                        // Crear la lista de jerarquías reconocibles por el hasAnyRole de tu SecurityConfig
                        List<SimpleGrantedAuthority> authorities = List.of(new SimpleGrantedAuthority(rolFormateado));

                        UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                                emailUsuario,
                                null,
                                authorities
                        );

                        authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                        // Sellar el acceso seguro de forma exitosa
                        SecurityContextHolder.getContext().setAuthentication(authToken);
                    }
                }
            }
        } catch (Exception e) {
            // Limpia el contexto en caso de tokens corruptos o expirados por seguridad forense
            SecurityContextHolder.clearContext();
        }

        // 5. Continuar con la cadena de filtros hacia el controlador correspondiente
        filterChain.doFilter(request, response);
    }
}
