package com.farmacia.fatifarma.venta.domain.model;

import lombok.*;
import java.math.BigDecimal;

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
    private BigDecimal precioUnitario;
    private String presentacionVenta;
    private Integer unidadesPorPresentacion;
}
