package com.farmacia.fatifarma.seguridad.adapters.out.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtAuthenticationFilterTest {

    @AfterEach
    void limpiarContextoDeSeguridad() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void conservaRolCuandoElCorreoContienePuntos() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer JWT_SECURE_ZONE.farmaceutico.demo@example.com.ROLE_FARMACEUTICO");

        new JwtAuthenticationFilter().doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        var autenticacion = SecurityContextHolder.getContext().getAuthentication();
        assertEquals("farmaceutico.demo@example.com", autenticacion.getPrincipal());
        assertTrue(autenticacion.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_FARMACEUTICO")));
    }
}