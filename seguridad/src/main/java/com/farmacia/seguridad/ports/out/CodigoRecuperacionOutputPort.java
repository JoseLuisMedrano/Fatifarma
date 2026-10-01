package com.farmacia.seguridad.ports.out;

import com.farmacia.seguridad.domain.model.CodigoRecuperacion;
import java.util.Optional;

public interface CodigoRecuperacionOutputPort {
    CodigoRecuperacion guardar(CodigoRecuperacion codigo);
    Optional<CodigoRecuperacion> buscarPorEmail(String email);
    Optional<CodigoRecuperacion> buscarPorEmailParaActualizacion(String email);
    void eliminarPorEmail(String email);
}
