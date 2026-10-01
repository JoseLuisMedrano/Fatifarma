package com.farmacia.fatifarma.venta.domain.model;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DetalleVenta {
    private Long id;
    private Long loteId;
    private String productoNombre;
    private Integer cantidad;
    private Double precioUnitario;
    private String presentacionVenta;
    private Integer unidadesPorPresentacion;
}
