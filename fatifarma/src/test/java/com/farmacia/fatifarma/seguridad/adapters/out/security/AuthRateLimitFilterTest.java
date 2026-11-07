package com.farmacia.fatifarma.seguridad.adapters.out.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthRateLimitFilterTest {

    private static final int MAX_PETICIONES = 3;
    private static final long VENTANA_MS = 60_000;

    private MockHttpServletRequest post(String uri, String ip) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("POST");
        request.setRequestURI(uri);
        request.setRemoteAddr(ip);
        return request;
    }

    @Test
    void rechazaConTooManyRequestsAlSuperarElLimiteDePeticiones() throws Exception {
        AuthRateLimitFilter filtro = new AuthRateLimitFilter(MAX_PETICIONES, VENTANA_MS);
        MockHttpServletResponse ultima = null;

        for (int i = 0; i < MAX_PETICIONES; i++) {
            ultima = new MockHttpServletResponse();
            filtro.doFilter(post("/api/v1/auth/login", "10.0.0.1"), ultima, new MockFilterChain());
            assertEquals(200, ultima.getStatus());
        }

        MockHttpServletResponse rechazada = new MockHttpServletResponse();
        filtro.doFilter(post("/api/v1/auth/login", "10.0.0.1"), rechazada, new MockFilterChain());

        assertEquals(429, rechazada.getStatus());
        assertTrue(rechazada.getHeader("Retry-After") != null);
        assertTrue(rechazada.getContentAsString().contains("Demasiadas solicitudes"));
    }

    @Test
    void elLimiteSeAplicaPorIpDeManeraIndependiente() throws Exception {
        AuthRateLimitFilter filtro = new AuthRateLimitFilter(MAX_PETICIONES, VENTANA_MS);

        for (int i = 0; i < MAX_PETICIONES + 1; i++) {
            filtro.doFilter(post("/api/v1/auth/login", "10.0.0.1"), new MockHttpServletResponse(), new MockFilterChain());
        }

        MockHttpServletResponse otraIp = new MockHttpServletResponse();
        filtro.doFilter(post("/api/v1/auth/login", "10.0.0.2"), otraIp, new MockFilterChain());

        assertEquals(200, otraIp.getStatus());
    }

    @Test
    void noAplicaLimiteAEndpointsQueNoSonDeAutenticacion() throws Exception {
        AuthRateLimitFilter filtro = new AuthRateLimitFilter(MAX_PETICIONES, VENTANA_MS);

        for (int i = 0; i < MAX_PETICIONES + 5; i++) {
            MockHttpServletResponse response = new MockHttpServletResponse();
            filtro.doFilter(post("/api/v1/inventario/categorias", "10.0.0.1"), response, new MockFilterChain());
            assertEquals(200, response.getStatus());
        }
    }

    @Test
    void noAplicaLimiteAOperacionesDeLecturaSobreAuth() throws Exception {
        AuthRateLimitFilter filtro = new AuthRateLimitFilter(MAX_PETICIONES, VENTANA_MS);
        MockHttpServletRequest request = post("/api/v1/auth/login", "10.0.0.1");
        request.setMethod("GET");

        MockHttpServletResponse response = new MockHttpServletResponse();
        filtro.doFilter(request, response, new MockFilterChain());

        assertEquals(200, response.getStatus());
    }
}
