package com.farmacia.fatifarma.venta.config;

import com.farmacia.fatifarma.venta.domain.service.VentasUseCase;
import com.farmacia.fatifarma.venta.ports.in.VentasInputPort;
import com.farmacia.fatifarma.venta.ports.out.VentasOutputPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BeanConfig {
    @Bean
    public VentasInputPort ventasInputPort(VentasOutputPort ventasOutputPort) {
        return new VentasUseCase(ventasOutputPort);
    }
}
