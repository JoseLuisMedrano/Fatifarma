package com.farmacia.fatifarma.seguridad.adapters.out.persistence;

import com.farmacia.fatifarma.seguridad.domain.model.CodigoRecuperacion;
import com.farmacia.fatifarma.seguridad.domain.model.Usuario;
import com.farmacia.fatifarma.seguridad.ports.out.CodigoRecuperacionOutputPort;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class MySQLCodigoRecuperacionAdapter implements CodigoRecuperacionOutputPort {
    private final SpringDataCodigoRecuperacion codigoRepository;
    private final SpringDataUsuarioRepository usuarioRepository;

    public MySQLCodigoRecuperacionAdapter(SpringDataCodigoRecuperacion codigoRepository,
                                          SpringDataUsuarioRepository usuarioRepository) {
        this.codigoRepository = codigoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public CodigoRecuperacion guardar(CodigoRecuperacion codigoRecuperacion) {
        UsuarioEntity usuario = usuarioRepository.getReferenceById(codigoRecuperacion.getUsuario().getId());
        CodigoRecuperacionEntity entity = CodigoRecuperacionEntity.builder()
                .id(codigoRecuperacion.getId())
                .usuario(usuario)
                .codigo(codigoRecuperacion.getCodigo())
                .fechaExpiracion(codigoRecuperacion.getFechaExpiracion())
                .utilizado(codigoRecuperacion.isUtilizado())
                .build();
        return toDomain(codigoRepository.save(entity));
    }

    @Override
    public Optional<CodigoRecuperacion> buscarActivo(Usuario usuario, String codigo) {
        UsuarioEntity usuarioEntity = usuarioRepository.getReferenceById(usuario.getId());
        return codigoRepository.findByUsuarioAndCodigoAndUtilizadoFalse(usuarioEntity, codigo)
                .map(MySQLCodigoRecuperacionAdapter::toDomain);
    }

    @Override
    public boolean existeCodigo(String codigo) {
        return codigoRepository.existsByCodigo(codigo);
    }

    private static CodigoRecuperacion toDomain(CodigoRecuperacionEntity entity) {
        return CodigoRecuperacion.builder()
                .id(entity.getId())
                .codigo(entity.getCodigo())
                .fechaExpiracion(entity.getFechaExpiracion())
                .utilizado(entity.isUtilizado())
                .usuario(Usuario.builder().id(entity.getUsuario().getId()).build())
                .build();
    }
}