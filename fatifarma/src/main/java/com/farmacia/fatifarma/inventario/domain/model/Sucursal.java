package com.farmacia.fatifarma.inventario.domain.model;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Sucursal {
    private Long id;
    private String nombreSucursal;
}
