package com.farmacia.fatifarma.seguridad.adapters.out.persistence;

import com.farmacia.fatifarma.seguridad.ports.out.TokenRevocadoOutputPort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class MySQLTokenRevocadoAdapter implements TokenRevocadoOutputPort {

    private static final long MAX_REVOCACIONES = 20_000;

    private final SpringDataTokenRevocado repository;

    public MySQLTokenRevocadoAdapter(SpringDataTokenRevocado repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public void revocarToken(String jti, String emailUsuario, long expiraEnMs) {
        if (jti == null || jti.isBlank() || repository.existsByJti(jti)) {
            return;
        }
        long ahora = System.currentTimeMillis();
        repository.save(TokenRevocadoEntity.builder()
                .jti(jti)
                .emailUsuario(emailUsuario)
                .ambito(TokenRevocadoEntity.AMBITO_TOKEN)
                .expiraEnMs(expiraEnMs)
                .revocadoEnMs(ahora)
                .build());
    }

    @Override
    @Transactional
    public void revocarTodosLosTokensDe(String emailUsuario, long expiraEnMs) {
        repository.save(TokenRevocadoEntity.builder()
                .emailUsuario(emailUsuario)
                .ambito(TokenRevocadoEntity.AMBITO_USUARIO)
                .expiraEnMs(expiraEnMs)
                .revocadoEnMs(System.currentTimeMillis())
                .build());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean estaRevocado(String jti, String emailUsuario, long emitidoEnMs) {
        if (emailUsuario == null || emailUsuario.isBlank()) {
            return false;
        }
        if (jti != null && !jti.isBlank() && repository.existsByJti(jti)) {
            return true;
        }
        return repository.existsByEmailUsuarioAndRevocadoEnMsGreaterThan(emailUsuario, emitidoEnMs);
    }

    @Override
    @Transactional
    public void purgarExpirados() {
        if (repository.count() > MAX_REVOCACIONES) {
            repository.deleteByExpiraEnMsLessThanEqual(System.currentTimeMillis());
        }
    }
}