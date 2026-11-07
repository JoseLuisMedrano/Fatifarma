package com.farmacia.fatifarma.seguridad.adapters.out.persistence;

import com.farmacia.fatifarma.seguridad.domain.model.Rol;
import com.farmacia.fatifarma.seguridad.domain.model.Usuario;
import com.farmacia.fatifarma.seguridad.domain.model.Actor;
import com.farmacia.fatifarma.seguridad.ports.out.UsuarioOutputPort;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class MySQLUsuarioAdapter implements UsuarioOutputPort {
    private final SpringDataUsuarioRepository usuarioRepository;
    private final SpringDataRolRepository rolRepository;

    public MySQLUsuarioAdapter(SpringDataUsuarioRepository usuarioRepository,
                               SpringDataRolRepository rolRepository) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
    }

    @Override
    public Usuario guardar(Usuario usuario) {
        String nombreRol = usuario.getRol().getNombrerol();
        RolEntity rol = rolRepository.findByNombreRol(nombreRol)
                .orElseThrow(() -> new IllegalStateException("El rol " + nombreRol + " no está configurado."));
        UsuarioEntity entity = UsuarioEntity.builder()
                .id(usuario.getId())
                .rol(rol)
                .nombre(usuario.getNombre())
                .email(usuario.getEmail())
                .password(usuario.getPassword())
                .build();
        return toDomain(usuarioRepository.save(entity));
    }

    @Override
    public Optional<Usuario> buscarPorEmail(String email) {
        return usuarioRepository.findByEmail(email).map(MySQLUsuarioAdapter::toDomain);
    }

    @Override
    public Optional<Usuario> buscarPorId(Long id) {
        return usuarioRepository.findById(id).map(MySQLUsuarioAdapter::toDomain);
    }

    @Override
    public boolean existePorEmail(String email) {
        return usuarioRepository.existsByEmail(email);
    }

    @Override
    public long contarUsuarios() {
        return usuarioRepository.count();
    }

    @Override
    public long contarPorRol(String rol) {
        return usuarioRepository.countByRol_NombreRol(rol);
    }

    @Override
    public void bloquearGestionUsuarios() {
        rolRepository.bloquearPorNombre(Actor.ROL_TECNICA)
                .orElseThrow(() -> new IllegalStateException("El rol TECNICA no está configurado."));
    }

    @Override
    public List<Usuario> listarTodos() {
        return usuarioRepository.findAllByOrderByIdAsc().stream()
                .map(MySQLUsuarioAdapter::toDomain)
                .toList();
    }

    private static Usuario toDomain(UsuarioEntity entity) {
        return Usuario.builder()
                .id(entity.getId())
                .rol(Rol.builder()
                        .id(entity.getRol().getId())
                        .nombrerol(entity.getRol().getNombreRol())
                        .build())
                .nombre(entity.getNombre())
                .email(entity.getEmail())
                .password(entity.getPassword())
                .build();
    }
}
