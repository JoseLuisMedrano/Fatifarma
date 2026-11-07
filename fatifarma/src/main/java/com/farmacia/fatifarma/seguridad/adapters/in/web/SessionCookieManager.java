package com.farmacia.fatifarma.seguridad.adapters.in.web;

import com.farmacia.fatifarma.seguridad.adapters.out.security.JwtAuthenticationFilter;
import com.farmacia.fatifarma.seguridad.domain.model.TokenEmitido;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@Component
public class SessionCookieManager {

    private final boolean secure;
    private final long duracionSesionMs;

    public SessionCookieManager(@Value("${fatifarma.session.cookie-secure:false}") boolean secure,
                                @Value("${fatifarma.jwt.expiration-ms}") long duracionSesionMs) {
        this.secure = secure;
        this.duracionSesionMs = duracionSesionMs;
    }

    /**
     * Cookie de sesion: HttpOnly impide que JavaScript la lea (mitiga XSS),
     * SameSite=Strict impide que viaje en peticiones originadas en otro sitio
     * (mitiga CSRF de forma estructural) y Secure exige HTTPS.
     */
    public ResponseCookie crear(String token) {
        return ResponseCookie.from(JwtAuthenticationFilter.COOKIE_TOKEN, token)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Strict")
                .path("/")
                .maxAge(duracionSesionMs / 1000)
                .build();
    }

    public ResponseCookie eliminar() {
        return ResponseCookie.from(JwtAuthenticationFilter.COOKIE_TOKEN, "")
                .httpOnly(true)
                .secure(secure)
                .sameSite("Strict")
                .path("/")
                .maxAge(0)
                .build();
    }

    public HttpHeaders cabeceraEliminacion() {
        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.SET_COOKIE, eliminar().toString());
        return headers;
    }
}