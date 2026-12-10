package com.farmacia.fatifarma.auditoria.adapters.in.web;

import com.farmacia.fatifarma.auditoria.application.AuditoriaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuditoriaInterceptor implements HandlerInterceptor {
    private static final Logger LOG = LoggerFactory.getLogger(AuditoriaInterceptor.class);
    private final AuditoriaService auditoriaService;

    public AuditoriaInterceptor(AuditoriaService auditoriaService) {
        this.auditoriaService = auditoriaService;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception exception) {
        if (!esOperacionConCambios(request.getMethod())) {
            return;
        }
        try {
            auditoriaService.registrar(request, response);
        } catch (RuntimeException error) {
            LOG.error("No se pudo guardar la acción {} {} en la bitácora.",
                    request.getMethod(), request.getRequestURI(), error);
        }
    }

    private boolean esOperacionConCambios(String metodo) {
        return "POST".equalsIgnoreCase(metodo)
                || "PUT".equalsIgnoreCase(metodo)
                || "PATCH".equalsIgnoreCase(metodo)
                || "DELETE".equalsIgnoreCase(metodo);
    }
}
