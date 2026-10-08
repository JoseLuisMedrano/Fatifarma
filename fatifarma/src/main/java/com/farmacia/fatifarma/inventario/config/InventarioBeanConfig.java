package com.farmacia.fatifarma.inventario.config;

import com.farmacia.fatifarma.inventario.domain.service.InventarioUseCase;
import com.farmacia.fatifarma.inventario.ports.in.InventarioInputPort;
import com.farmacia.fatifarma.inventario.ports.out.InventarioOutputPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class InventarioBeanConfig {

    @Bean
    public InventarioInputPort inventarioInputPort(InventarioOutputPort inventarioOutputPort) {
        // Enlaza de forma transparente el puerto de entrada del dominio con el adaptador de salida de MySQL
        return new InventarioUseCase(inventarioOutputPort);
    }
}
