package com.farmacia.seguridad.adapters.config;

import com.farmacia.seguridad.domain.service.AuthUseCase;
import com.farmacia.seguridad.ports.in.SeguridadInputPort;
import com.farmacia.seguridad.ports.out.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BeanConfig {

    @Bean
    public SeguridadInputPort authUseCase(
            UsuarioOutputPort usuarioOutputPort,
            TokenOutputPort tokenOutputPort,
            PasswordEncoderOutputPort passwordEncoderOutputPort,
            NotificacionesClientPort notificacionesClientPort,
            CodigoRecuperacionOutputPort codigoRecuperacionOutputPort,
            @Value("${fatifarma.auth.exponer-codigo-recuperacion:false}")
            boolean exponerCodigoEnRespuesta) {

        return new AuthUseCase(
                usuarioOutputPort,
                tokenOutputPort,
                passwordEncoderOutputPort,
                notificacionesClientPort,
                codigoRecuperacionOutputPort,
                exponerCodigoEnRespuesta
        );
    }
}
