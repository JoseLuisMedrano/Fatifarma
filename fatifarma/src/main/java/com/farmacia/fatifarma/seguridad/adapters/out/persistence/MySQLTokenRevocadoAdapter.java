package com.farmacia.fatifarma.seguridad.adapters.out.persistence;

import com.farmacia.fatifarma.seguridad.ports.out.TokenRevocadoOutputPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Repository
public class MySQLTokenRevocadoAdapter implements TokenRevocadoOutputPort {

    private static final Logger log = LoggerFactory.getLogger(MySQLTokenRevocadoAdapter.class);
    private static final long MAX_REVOCACIONES = 20_000;
    private static final Duration CACHE_VALIDITY = Duration.ofSeconds(60);
    private static final String CACHE_PREFIX = "fatifarma:auth:revocation:";
    private static final String TOKEN_REVOKED = "R";
    private static final String TOKEN_VALID = "V";
    private static final String USER_REVOCATION_SCRIPT = """
            local current = redis.call('GET', KEYS[1])
            local candidate = tonumber(ARGV[1])
            local ttl = tonumber(ARGV[2])
            if not current or tonumber(current) < candidate then
                redis.call('SET', KEYS[1], ARGV[1], 'PX', ttl)
            elseif redis.call('PTTL', KEYS[1]) < ttl then
                redis.call('PEXPIRE', KEYS[1], ttl)
            end
            return 1
            """;
    private static final String TOKEN_CACHE_SCRIPT = """
            local current = redis.call('GET', KEYS[1])
            if ARGV[1] == 'V' and current == 'R' then
                return 0
            end
            redis.call('SET', KEYS[1], ARGV[1], 'PX', ARGV[2])
            return 1
            """;

    private final SpringDataTokenRevocado repository;
    private final StringRedisTemplate redis;
    private final DefaultRedisScript<Long> updateUserRevocationScript =
            new DefaultRedisScript<>(USER_REVOCATION_SCRIPT, Long.class);
    private final DefaultRedisScript<Long> updateTokenCacheScript =
            new DefaultRedisScript<>(TOKEN_CACHE_SCRIPT, Long.class);

    public MySQLTokenRevocadoAdapter(
            SpringDataTokenRevocado repository,
            StringRedisTemplate redis) {
        this.repository = repository;
        this.redis = redis;
    }

    @Override
    @Transactional
    public void revocarToken(String jti, String emailUsuario, long expiraEnMs) {
        if (jti == null || jti.isBlank()) {
            return;
        }
        long ahora = System.currentTimeMillis();
        if (!repository.existsByJti(jti)) {
            repository.save(TokenRevocadoEntity.builder()
                    .jti(jti)
                    .emailUsuario(emailUsuario)
                    .ambito(TokenRevocadoEntity.AMBITO_TOKEN)
                    .expiraEnMs(expiraEnMs)
                    .revocadoEnMs(ahora)
                    .build());
        }
        guardarTokenEnCache(jti, TOKEN_REVOKED, expiraEnMs - ahora);
    }

    @Override
    @Transactional
    public void revocarTodosLosTokensDe(String emailUsuario, long expiraEnMs) {
        long ahora = System.currentTimeMillis();
        TokenRevocadoEntity revocacion = repository.save(TokenRevocadoEntity.builder()
                .emailUsuario(emailUsuario)
                .ambito(TokenRevocadoEntity.AMBITO_USUARIO)
                .expiraEnMs(expiraEnMs)
                .revocadoEnMs(ahora)
                .build());
        actualizarRevocacionUsuario(emailUsuario, revocacion.getRevocadoEnMs(), expiraEnMs - ahora);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean estaRevocado(String jti, String emailUsuario, long emitidoEnMs, long expiraEnMs) {
        if (jti == null || jti.isBlank() || emailUsuario == null || emailUsuario.isBlank()) {
            return true;
        }

        long ahora = System.currentTimeMillis();
        long ttlTokenMs = expiraEnMs - ahora;
        if (ttlTokenMs <= 0) {
            return true;
        }

        String cutoffUsuario;
        try {
            cutoffUsuario = redis.opsForValue().get(claveUsuario(emailUsuario));
        } catch (DataAccessException e) {
            log.warn("No se pudo consultar la caché Redis; se verificará la revocación JWT directamente en PostgreSQL.", e);
            return verificarEnPostgres(jti, emailUsuario, emitidoEnMs);
        }
        if (cutoffUsuario == null) {
            cutoffUsuario = cargarRevocacionUsuario(emailUsuario, ahora, ttlTokenMs);
        }

        if (Long.parseLong(cutoffUsuario) >= emitidoEnMs && emitidoEnMs > 0) {
            guardarTokenEnCache(jti, TOKEN_REVOKED, ttlTokenMs);
            return true;
        }

        String estadoToken;
        try {
            estadoToken = redis.opsForValue().get(claveToken(jti));
        } catch (DataAccessException e) {
            log.warn("No se pudo consultar la caché Redis; se verificará la revocación JWT directamente en PostgreSQL.", e);
            return verificarEnPostgres(jti, emailUsuario, emitidoEnMs);
        }
        if (TOKEN_REVOKED.equals(estadoToken)) {
            return true;
        }
        if (TOKEN_VALID.equals(estadoToken)) {
            return false;
        }

        boolean revocado = verificarEnPostgres(jti, emailUsuario, emitidoEnMs);
        guardarTokenEnCache(jti, revocado ? TOKEN_REVOKED : TOKEN_VALID,
                revocado ? ttlTokenMs : Math.min(ttlTokenMs, CACHE_VALIDITY.toMillis()));
        return revocado;
    }

    private boolean verificarEnPostgres(String jti, String emailUsuario, long emitidoEnMs) {
        return repository.existsByJti(jti)
                || repository.existsByEmailUsuarioAndRevocadoEnMsGreaterThan(emailUsuario, emitidoEnMs);
    }

    private String cargarRevocacionUsuario(String emailUsuario, long ahora, long ttlTokenMs) {
        Optional<TokenRevocadoEntity> ultimaRevocacion = repository
                .findFirstByEmailUsuarioAndAmbitoAndExpiraEnMsGreaterThanOrderByRevocadoEnMsDesc(
                        emailUsuario, TokenRevocadoEntity.AMBITO_USUARIO, ahora);
        if (ultimaRevocacion.isPresent()) {
            TokenRevocadoEntity revocacion = ultimaRevocacion.get();
            long ttl = Math.min(ttlTokenMs, revocacion.getExpiraEnMs() - ahora);
            if (ttl > 0) {
                actualizarRevocacionUsuario(emailUsuario, revocacion.getRevocadoEnMs(), ttl);
            }
            return Long.toString(revocacion.getRevocadoEnMs());
        }

        actualizarRevocacionUsuario(emailUsuario, 0,
                Math.min(ttlTokenMs, CACHE_VALIDITY.toMillis()));
        return "0";
    }

    private void guardarTokenEnCache(String jti, String estado, long ttlMs) {
        if (ttlMs > 0) {
            try {
                redis.execute(updateTokenCacheScript, List.of(claveToken(jti)),
                        estado, Long.toString(ttlMs));
            } catch (DataAccessException e) {
                log.warn("No se pudo actualizar la caché Redis del token revocado {}.", jti, e);
            }
        }
    }

    private void actualizarRevocacionUsuario(String emailUsuario, long revocadoEnMs, long ttlMs) {
        if (ttlMs > 0) {
            try {
                redis.execute(updateUserRevocationScript, List.of(claveUsuario(emailUsuario)),
                        Long.toString(revocadoEnMs), Long.toString(ttlMs));
            } catch (DataAccessException e) {
                log.warn("No se pudo actualizar la caché Redis de revocaciones del usuario.", e);
            }
        }
    }

    private String claveToken(String jti) {
        return CACHE_PREFIX + "token:" + jti;
    }

    private String claveUsuario(String emailUsuario) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(emailUsuario.trim().toLowerCase().getBytes(StandardCharsets.UTF_8));
            return CACHE_PREFIX + "user:" + HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("No se pudo generar la clave de caché de revocación.", e);
        }
    }

    @Override
    @Transactional
    public void purgarExpirados() {
        if (repository.count() > MAX_REVOCACIONES) {
            repository.deleteByExpiraEnMsLessThanEqual(System.currentTimeMillis());
        }
    }
}
