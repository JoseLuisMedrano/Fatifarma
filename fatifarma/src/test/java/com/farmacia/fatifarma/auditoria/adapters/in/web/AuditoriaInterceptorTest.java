package com.farmacia.fatifarma.auditoria.adapters.in.web;

import com.farmacia.fatifarma.auditoria.application.AuditoriaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class AuditoriaInterceptorTest {
    @Test
    void registraUnaOperacionQuePuedeCambiarDatos() {
        AuditoriaService service = mock(AuditoriaService.class);
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        org.mockito.Mockito.when(request.getMethod()).thenReturn("POST");

        new AuditoriaInterceptor(service).afterCompletion(request, response, new Object(), null);

        verify(service).registrar(request, response);
    }

    @Test
    void noRegistraUnaConsultaDeLectura() {
        AuditoriaService service = mock(AuditoriaService.class);
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        org.mockito.Mockito.when(request.getMethod()).thenReturn("GET");

        new AuditoriaInterceptor(service).afterCompletion(request, response, new Object(), null);

        verify(service, never()).registrar(request, response);
    }
}
