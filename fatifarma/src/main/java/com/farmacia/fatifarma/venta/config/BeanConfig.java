package com.farmacia.fatifarma.venta.config;

import com.farmacia.fatifarma.venta.domain.service.VentasUseCase;
import com.farmacia.fatifarma.venta.ports.in.VentasInputPort;
import com.farmacia.fatifarma.venta.ports.out.VentasOutputPort;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class BeanConfig {
    @Bean
    public VentasInputPort ventasInputPort(VentasOutputPort ventasOutputPort) {
        return new VentasUseCase(ventasOutputPort);
    }

    @Bean
    @Primary
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return mapper;
    }
}
