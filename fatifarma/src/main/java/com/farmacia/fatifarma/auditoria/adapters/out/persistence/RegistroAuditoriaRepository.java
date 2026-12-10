package com.farmacia.fatifarma.auditoria.adapters.out.persistence;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface RegistroAuditoriaRepository extends JpaRepository<RegistroAuditoriaEntity, Long> {
    List<RegistroAuditoriaEntity> findAllByOrderByFechaHoraDesc(Pageable pageable);
}
