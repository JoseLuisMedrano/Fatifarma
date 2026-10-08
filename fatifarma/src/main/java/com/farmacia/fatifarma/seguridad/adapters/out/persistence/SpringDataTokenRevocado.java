package com.farmacia.fatifarma.seguridad.adapters.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataTokenRevocado extends JpaRepository<TokenRevocadoEntity, Long> {

    boolean existsByJti(String jti);

    boolean existsByEmailUsuarioAndRevocadoEnMsGreaterThan(String emailUsuario, long limiteEnMs);

    long deleteByExpiraEnMsLessThanEqual(long limiteEnMs);
}