package com.farmacia.seguridad.adapters.out.persistence;

import com.farmacia.seguridad.domain.model.Usuario;
import com.farmacia.seguridad.domain.model.Rol;
import com.farmacia.seguridad.ports.out.UsuarioOutputPort;
import org.springframework.stereotype.Component;
import java.util.Optional;

@Component
public class MySQLUsuarioAdapter implements UsuarioOutputPort {

    private final SpringDataUsuarioRepository usuarioRepository;
    private final SpringDataRolRepository rolRepository;

    public MySQLUsuarioAdapter(SpringDataUsuarioRepository usuarioRepository, SpringDataRolRepository rolRepository) {
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
    }

    @Override
    public Usuario guardarUsuario(Usuario usuario) {
        // =========================================================================
        // CORREGIDO: Buscamos el rol relacional en MySQL por su ID de llave primaria
        // Esto permite que el mapeo sea 100% compatible con tu payload de React.
        // =========================================================================
        RolEntity rolEntity = rolRepository.findById(usuario.getRol().getId())
                .orElseThrow(() -> new RuntimeException("Error relacional: El ID de rol solicitado no existe en la base de datos MySQL."));

        UsuarioEntity entity = UsuarioEntity.builder()
                .id(usuario.getId())
                .nombre(usuario.getNombre())
                .email(usuario.getEmail())
                .password(usuario.getPassword())
                .rol(rolEntity)
                .build();

        UsuarioEntity guardado = usuarioRepository.save(entity);
        return mapearADominio(guardado);
    }

    @Override
    public Optional<Usuario> buscarPorEmail(String email) {
        return usuarioRepository.findByEmail(email).map(this::mapearADominio);
    }

    @Override
    public Optional<Rol> buscarRolPorNombre(String nombreRol) {
        return rolRepository.findByNombreRol(nombreRol)
                .map(entity -> new Rol(entity.getId(), entity.getNombreRol()));
    }

    // =========================================================================
    // CORREGIDO: Implementación del nuevo puerto obligatorio para buscar roles por ID
    // Resuelve el contrato de firma y descongela la compilación de Maven.
    // =========================================================================
    @Override
    public Optional<Rol> buscarRolPorId(Long id) {
        return rolRepository.findById(id)
                .map(entity -> new Rol(entity.getId(), entity.getNombreRol()));
    }

    @Override
    public Optional<Usuario> buscarPorNombre(String nombre) {
        return usuarioRepository.findByNombre(nombre).map(this::mapearADominio);
    }

    private Usuario mapearADominio(UsuarioEntity entity) {
        if (entity == null) return null;

        Rol rolDominio = entity.getRol() != null
                ? new Rol(entity.getRol().getId(), entity.getRol().getNombreRol())
                : null;

        return Usuario.builder()
                .id(entity.getId())
                .nombre(entity.getNombre())
                .email(entity.getEmail())
                .password(entity.getPassword())
                .rol(rolDominio)
                .build();
    }
}
