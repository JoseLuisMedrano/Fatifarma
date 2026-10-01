package com.farmacia.seguridad.adapters.out.persistence;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface SpringDataCodigoRecuperacionRepository
        extends JpaRepository<CodigoRecuperacionEntity, Long> {

    Optional<CodigoRecuperacionEntity> findByEmail(String email);

    void deleteByEmail(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CodigoRecuperacionEntity c where c.email = :email")
    Optional<CodigoRecuperacionEntity> findByEmailForUpdate(
            @Param("email") String email
    );
}