package com.farmacia.seguridad.adapters.out.security;

import com.farmacia.seguridad.ports.out.NotificacionesClientPort;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class NotificacionesAdapter implements NotificacionesClientPort {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(NotificacionesAdapter.class);

    @Override
    public void enviarAlertaRecuperacion(Map<String, Object> datosAlerta) {
        throw new IllegalStateException(
                "El envío de correo está desactivado. Usa el modo local de recuperación."
        );
    }

    @Override
    public void enviarAlertaFraude(Map<String, Object> datosAlerta) {
        LOGGER.warn(
                "Alerta de fraude detectada. Tipo: {}",
                datosAlerta.get("tipoAlerta")
        );
    }
}