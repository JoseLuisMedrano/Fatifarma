package com.farmacia.fatifarma.seguridad.adapters.out.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Limita la tasa de peticiones sobre los endpoints publicos de autenticacion
 * (ventana fija por IP de origen) para complementar el bloqueo por cuenta.
 * El contador es en memoria: se pierde al reiniciar y no se comparte entre instancias.
 */
@Component
public class AuthRateLimitFilter extends OncePerRequestFilter {

    private static final Set<String> SUFIJOS_PROTEGIDOS = Set.of(
            "/login", "/register", "/registrar", "/reset-password", "/restablecer-clave", "/recuperar", "/solicitar-codigo"
    );

    private static final int MAX_IP_VIGENTES = 10_000;

    private final int maxPeticiones;
    private final long ventanaMs;
    private final Map<String, Ventana> peticionesPorIp = new ConcurrentHashMap<>();

    public AuthRateLimitFilter(@Value("${fatifarma.security.rate-limit.max-requests:20}") int maxPeticiones,
                               @Value("${fatifarma.security.rate-limit.window-ms:60000}") long ventanaMs) {
        this.maxPeticiones = maxPeticiones;
        this.ventanaMs = ventanaMs;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        if (!HttpMethod.POST.matches(request.getMethod()) || !esEndpointDeAutenticacion(request.getRequestURI())) {
            filterChain.doFilter(request, response);
            return;
        }

        if (peticionesPorIp.size() > MAX_IP_VIGENTES) {
            purgarVentanasExpiradas();
        }

        long ahora = System.currentTimeMillis();
        Ventana ventana = peticionesPorIp.compute(claveDeIp(request), (ip, vigente) ->
                vigente == null || vigente.expiraEn <= ahora ? new Ventana(ahora + ventanaMs) : vigente);

        if (ventana.conteo.incrementAndGet() > maxPeticiones) {
            long retryAfter = Math.max(1, (ventana.expiraEn - ahora) / 1000);
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader("Retry-After", String.valueOf(retryAfter));
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write(
                    "{\"error\":\"Demasiadas solicitudes. Intente nuevamente en " + retryAfter + " segundos.\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private boolean esEndpointDeAutenticacion(String uri) {
        if (uri == null) {
            return false;
        }
        return SUFIJOS_PROTEGIDOS.stream().anyMatch(uri::endsWith);
    }

    // Se usa la direccion real de la conexion: X-Forwarded-For es falsificable
    // por el cliente mientras no exista un proxy inverso de confianza configurado.
    private String claveDeIp(HttpServletRequest request) {
        String ip = request.getRemoteAddr();
        return ip == null || ip.isBlank() ? "desconocida" : ip;
    }

    private void purgarVentanasExpiradas() {
        long ahora = System.currentTimeMillis();
        peticionesPorIp.entrySet().removeIf(entry -> entry.getValue().expiraEn <= ahora);
    }

    private static class Ventana {
        private final long expiraEn;
        private final AtomicInteger conteo = new AtomicInteger(0);

        private Ventana(long expiraEn) {
            this.expiraEn = expiraEn;
        }
    }
}
