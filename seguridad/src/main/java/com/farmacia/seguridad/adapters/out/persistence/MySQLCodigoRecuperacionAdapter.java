package com.farmacia.seguridad.adapters.out.persistence;

import com.farmacia.seguridad.domain.model.CodigoRecuperacion;
import com.farmacia.seguridad.ports.out.CodigoRecuperacionOutputPort;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class MySQLCodigoRecuperacionAdapter
        implements CodigoRecuperacionOutputPort {

    private final SpringDataCodigoRecuperacionRepository repository;

    public MySQLCodigoRecuperacionAdapter(
            SpringDataCodigoRecuperacionRepository repository) {
        this.repository = repository;
    }

    @Override
    public CodigoRecuperacion guardar(CodigoRecuperacion codigo) {
        CodigoRecuperacionEntity entity = CodigoRecuperacionEntity.builder()
                .id(codigo.getId())
                .email(codigo.getEmail())
                .codigoHash(codigo.getCodigoHash())
                .expiraEn(codigo.getExpiraEn())
                .intentosFallidos(codigo.getIntentosFallidos())
                .build();

        return mapear(repository.save(entity));
    }

    @Override
    public Optional<CodigoRecuperacion> buscarPorEmail(String email) {
        return repository.findByEmail(email).map(this::mapear);
    }

    @Override
    public Optional<CodigoRecuperacion> buscarPorEmailParaActualizacion(
            String email) {
        return repository.findByEmailForUpdate(email).map(this::mapear);
    }

    private CodigoRecuperacion mapear(CodigoRecuperacionEntity entity) {
        return CodigoRecuperacion.builder()
                .id(entity.getId())
                .email(entity.getEmail())
                .codigoHash(entity.getCodigoHash())
                .expiraEn(entity.getExpiraEn())
                .intentosFallidos(entity.getIntentosFallidos())
                .build();
    }
    @Override
    @Transactional
    public void eliminarPorEmail(String email) {
        repository.deleteByEmail(email);
    }
}