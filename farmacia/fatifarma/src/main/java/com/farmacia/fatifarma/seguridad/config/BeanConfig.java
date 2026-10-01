package com.farmacia.fatifarma.seguridad.config;

import com.farmacia.fatifarma.seguridad.domain.service.AuthUseCase;
import com.farmacia.fatifarma.seguridad.ports.in.SeguridadInputPort;
import com.farmacia.fatifarma.seguridad.ports.out.PasswordEncoderOutputPort;
import com.farmacia.fatifarma.seguridad.ports.out.TokenOutputPort;
import com.farmacia.fatifarma.seguridad.ports.out.UsuarioOutputPort;
import com.farmacia.fatifarma.seguridad.ports.out.CodigoRecuperacionOutputPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration("seguridadBeanConfig")
public class BeanConfig {
    @Bean
    public SeguridadInputPort seguridadInputPort(UsuarioOutputPort usuarioOutputPort,
                                                 PasswordEncoderOutputPort passwordEncoderOutputPort,
                                                 TokenOutputPort tokenOutputPort,
                                                 CodigoRecuperacionOutputPort codigoRecuperacionOutputPort) {
        return new AuthUseCase(usuarioOutputPort, passwordEncoderOutputPort, tokenOutputPort,
                codigoRecuperacionOutputPort);
    }
}
