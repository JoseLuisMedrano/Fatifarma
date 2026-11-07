package com.farmacia.fatifarma.seguridad.adapters.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SpringDataUsuarioRepository extends JpaRepository<UsuarioEntity, Long> {
    Optional<UsuarioEntity> findByEmail(String email);
    boolean existsByEmail(String email);
    long countByRol_NombreRol(String nombreRol);

    @EntityGraph(attributePaths = "rol")
    List<UsuarioEntity> findAllByOrderByIdAsc();
}
