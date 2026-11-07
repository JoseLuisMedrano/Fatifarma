package com.farmacia.fatifarma.seguridad.adapters.out.persistence;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MySQLTokenRevocadoAdapterTest {

    private final SpringDataTokenRevocado repository = mock(SpringDataTokenRevocado.class);
    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);
    @SuppressWarnings("unchecked")
    private final ValueOperations<String, String> values = mock(ValueOperations.class);
    private final MySQLTokenRevocadoAdapter adapter = new MySQLTokenRevocadoAdapter(repository, redis);

    @BeforeEach
    void configurarRedis() {
        when(redis.opsForValue()).thenReturn(values);
    }

    @Test
    void losTokensEnCacheSeValidanSinConsultarPostgres() {
        when(values.get(anyString())).thenReturn("0", "V");

        assertFalse(adapter.estaRevocado("jti-valido", "usuario@fatifarma.pe", 100,
                System.currentTimeMillis() + 60_000));

        verify(repository, never()).existsByJti(anyString());
        verify(repository, never()).existsByEmailUsuarioAndRevocadoEnMsGreaterThan(anyString(), anyLong());
    }

    @Test
    void unTokenSinCacheSeCompruebaEnPostgresYSeAlmacenaConTtl() {
        when(values.get(anyString())).thenReturn(null).thenReturn(null);
        when(repository.findFirstByEmailUsuarioAndAmbitoAndExpiraEnMsGreaterThanOrderByRevocadoEnMsDesc(
                anyString(), anyString(), anyLong())).thenReturn(Optional.empty());

        assertFalse(adapter.estaRevocado("jti-nuevo", "usuario@fatifarma.pe", 100, System.currentTimeMillis() + 60_000));

        verify(repository).existsByJti("jti-nuevo");
        verify(repository).existsByEmailUsuarioAndRevocadoEnMsGreaterThan("usuario@fatifarma.pe", 100);
    }

    @Test
    void elCorteDeRevocacionGlobalBloqueaTokensAnterioresSinConsultarPostgres() {
        when(values.get(anyString())).thenReturn("200");

        assertTrue(adapter.estaRevocado("jti-anterior", "usuario@fatifarma.pe", 100,
                System.currentTimeMillis() + 60_000));

        verify(repository, never()).existsByJti(anyString());
        verify(repository, never()).existsByEmailUsuarioAndRevocadoEnMsGreaterThan(anyString(), anyLong());
    }

    @Test
    void siRedisNoRespondeUsaPostgresComoRespaldo() {
        when(values.get(anyString())).thenThrow(new RedisConnectionFailureException("Redis no disponible"));
        when(repository.existsByJti("jti-revocado")).thenReturn(true);

        assertTrue(adapter.estaRevocado("jti-revocado", "usuario@fatifarma.pe", 100,
                System.currentTimeMillis() + 60_000));

        verify(repository).existsByJti("jti-revocado");
    }
}
