package com.farmacia.fatifarma.seguridad.config;

import com.farmacia.fatifarma.seguridad.domain.service.AuthUseCase;
import com.farmacia.fatifarma.seguridad.ports.in.SeguridadInputPort;
import com.farmacia.fatifarma.seguridad.ports.out.CodigoRecuperacionOutputPort;
import com.farmacia.fatifarma.seguridad.ports.out.LoginAttemptOutputPort;
import com.farmacia.fatifarma.seguridad.ports.out.PasswordEncoderOutputPort;
import com.farmacia.fatifarma.seguridad.ports.out.TokenOutputPort;
import com.farmacia.fatifarma.seguridad.ports.out.TokenRevocadoOutputPort;
import com.farmacia.fatifarma.seguridad.ports.out.UsuarioOutputPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration("seguridadBeanConfig")
public class BeanConfig {
    @Bean
    public SeguridadInputPort seguridadInputPort(UsuarioOutputPort usuarioOutputPort,
                                                 PasswordEncoderOutputPort passwordEncoderOutputPort,
                                                 TokenOutputPort tokenOutputPort,
                                                 CodigoRecuperacionOutputPort codigoRecuperacionOutputPort,
                                                 LoginAttemptOutputPort loginAttemptOutputPort,
                                                 TokenRevocadoOutputPort tokenRevocadoOutputPort,
                                                 @Value("${fatifarma.jwt.expiration-ms}") long duracionSesionMs) {
        return new AuthUseCase(usuarioOutputPort, passwordEncoderOutputPort, tokenOutputPort,
                codigoRecuperacionOutputPort, loginAttemptOutputPort, tokenRevocadoOutputPort,
                duracionSesionMs);
    }
}