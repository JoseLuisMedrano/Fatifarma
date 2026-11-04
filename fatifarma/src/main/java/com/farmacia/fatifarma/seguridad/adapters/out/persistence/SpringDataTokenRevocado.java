package com.farmacia.fatifarma.seguridad.adapters.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataTokenRevocado extends JpaRepository<TokenRevocadoEntity, Long> {

    boolean existsByJti(String jti);

    boolean existsByEmailUsuarioAndRevocadoEnMsGreaterThan(String emailUsuario, long limiteEnMs);

    java.util.Optional<TokenRevocadoEntity> findFirstByEmailUsuarioAndAmbitoAndExpiraEnMsGreaterThanOrderByRevocadoEnMsDesc(
            String emailUsuario, String ambito, long ahoraEnMs);

    long deleteByExpiraEnMsLessThanEqual(long limiteEnMs);
}