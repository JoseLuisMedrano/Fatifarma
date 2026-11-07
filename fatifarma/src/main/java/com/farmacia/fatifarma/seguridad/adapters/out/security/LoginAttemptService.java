package com.farmacia.fatifarma.seguridad.adapters.out.security;

import com.farmacia.fatifarma.seguridad.ports.out.LoginAttemptOutputPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Adaptador en memoria del control anti-fuerza bruta.
 * El estado vive en el proceso: se pierde al reiniciar la aplicacion y no se
 * comparte entre instancias, por lo que en un despliegue con varias instancias
 * debe reemplazarse por un almacen compartido (Redis, tabla de intentos).
 */
@Component
public class LoginAttemptService implements LoginAttemptOutputPort {

    private static final String PREFIJO_RECUPERACION = "recuperacion::";
    private static final int MAX_CLAVES_VIGENTES = 10_000;

    private final int maxIntentosFallidos;
    private final Duration duracionBloqueo;
    private final int maxIntentosCodigoRecuperacion;
    private final Duration duracionBloqueoCodigoRecuperacion;
    private final Map<String, AttemptState> intentos = new ConcurrentHashMap<>();

    @Autowired
    public LoginAttemptService(@Value("${fatifarma.security.login.max-attempts:5}") int maxIntentosFallidos,
                               @Value("${fatifarma.security.login.block-minutes:15}") long minutosBloqueo,
                               @Value("${fatifarma.security.recovery.max-attempts:5}") int maxIntentosCodigoRecuperacion,
                               @Value("${fatifarma.security.recovery.block-minutes:15}") long minutosBloqueoRecuperacion) {
        this(maxIntentosFallidos, Duration.ofMinutes(minutosBloqueo),
                maxIntentosCodigoRecuperacion, Duration.ofMinutes(minutosBloqueoRecuperacion));
    }

    public LoginAttemptService(int maxIntentosFallidos, Duration duracionBloqueo,
                               int maxIntentosCodigoRecuperacion, Duration duracionBloqueoCodigoRecuperacion) {
        this.maxIntentosFallidos = maxIntentosFallidos;
        this.duracionBloqueo = duracionBloqueo;
        this.maxIntentosCodigoRecuperacion = maxIntentosCodigoRecuperacion;
        this.duracionBloqueoCodigoRecuperacion = duracionBloqueoCodigoRecuperacion;
    }

    @Override
    public boolean isBlocked(String identifier) {
        return estaBloqueado(normalizar(identifier), maxIntentosFallidos, duracionBloqueo);
    }

    @Override
    public void recordFailedAttempt(String identifier) {
        registrarIntentoFallido(normalizar(identifier), maxIntentosFallidos, duracionBloqueo);
    }

    @Override
    public void recordSuccessfulAttempt(String identifier) {
        intentos.remove(normalizar(identifier));
    }

    @Override
    public long getSecondsUntilUnblock(String identifier) {
        return segundosRestantes(normalizar(identifier));
    }

    @Override
    public boolean isRecoveryCodeBlocked(String email) {
        return estaBloqueado(claveRecuperacion(email), maxIntentosCodigoRecuperacion, duracionBloqueoCodigoRecuperacion);
    }

    @Override
    public void recordFailedRecoveryCodeAttempt(String email) {
        registrarIntentoFallido(claveRecuperacion(email), maxIntentosCodigoRecuperacion, duracionBloqueoCodigoRecuperacion);
    }

    @Override
    public void recordSuccessfulRecoveryCodeAttempt(String email) {
        intentos.remove(claveRecuperacion(email));
    }

    @Override
    public long getRecoveryCodeSecondsUntilUnblock(String email) {
        return segundosRestantes(claveRecuperacion(email));
    }

    private boolean estaBloqueado(String clave, int maxIntentos, Duration duracion) {
        AttemptState state = intentos.get(clave);
        if (state == null || state.bloqueadoHasta == null) {
            return false;
        }
        if (state.bloqueadoHasta.isAfter(Instant.now())) {
            return true;
        }
        intentos.remove(clave, state);
        return false;
    }

    private void registrarIntentoFallido(String clave, int maxIntentos, Duration duracion) {
        if (intentos.size() > MAX_CLAVES_VIGENTES) {
            purgarEstadosExpirados();
        }

        AttemptState state = intentos.computeIfAbsent(clave, key -> new AttemptState());
        Instant ahora = Instant.now();

        if (state.bloqueadoHasta != null) {
            if (state.bloqueadoHasta.isAfter(ahora)) {
                return;
            }
            // El bloqueo anterior expiro: el contador vuelve a cero
            state.bloqueadoHasta = null;
            state.intentosFallidos.set(0);
        }

        if (state.intentosFallidos.incrementAndGet() >= maxIntentos) {
            state.bloqueadoHasta = ahora.plus(duracion);
        }
    }

    private long segundosRestantes(String clave) {
        AttemptState state = intentos.get(clave);
        if (state == null || state.bloqueadoHasta == null) {
            return 0;
        }
        return Math.max(Duration.between(Instant.now(), state.bloqueadoHasta).getSeconds(), 0);
    }

    private void purgarEstadosExpirados() {
        Instant ahora = Instant.now();
        intentos.entrySet().removeIf(entry -> entry.getValue().bloqueadoHasta != null
                && !entry.getValue().bloqueadoHasta.isAfter(ahora));
    }

    private String claveRecuperacion(String email) {
        return PREFIJO_RECUPERACION + normalizar(email);
    }

    private String normalizar(String identifier) {
        return identifier == null ? "" : identifier.trim().toLowerCase();
    }

    private static class AttemptState {
        private final AtomicInteger intentosFallidos = new AtomicInteger(0);
        private volatile Instant bloqueadoHasta;
    }
}
