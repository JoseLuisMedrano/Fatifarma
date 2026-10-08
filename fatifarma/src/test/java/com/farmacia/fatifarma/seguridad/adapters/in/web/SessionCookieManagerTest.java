package com.farmacia.fatifarma.seguridad.adapters.in.web;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseCookie;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SessionCookieManagerTest {

    @Test
    void laCookieDeSesionEsHttpOnlyYSameSiteStrict() {
        ResponseCookie cookie = new SessionCookieManager(false, 3_600_000L).crear("jwt-de-prueba");

        assertEquals("fatifarma_token", cookie.getName());
        assertEquals("jwt-de-prueba", cookie.getValue());
        assertTrue(cookie.isHttpOnly(), "HttpOnly impide que JavaScript lea el token");
        assertEquals("Strict", cookie.getSameSite());
        assertEquals("/", cookie.getPath());
        assertEquals(Duration.ofHours(1), cookie.getMaxAge());
    }

    @Test
    void secureSeActivaParaProduccionYSeDesactivaEnDesarrollo() {
        assertTrue(new SessionCookieManager(true, 3_600_000L).crear("jwt").isSecure(),
                "en produccion la cookie debe exigir HTTPS");
        assertFalse(new SessionCookieManager(false, 3_600_000L).crear("jwt").isSecure(),
                "en desarrollo sobre HTTP la cookie Secure seria rechazada por el navegador");
    }

    @Test
    void laCookieDeEliminacionExpiraDeInmediato() {
        ResponseCookie cookie = new SessionCookieManager(false, 3_600_000L).eliminar();

        assertEquals(Duration.ZERO, cookie.getMaxAge());
        assertEquals("", cookie.getValue());
        assertTrue(cookie.isHttpOnly());
    }
}