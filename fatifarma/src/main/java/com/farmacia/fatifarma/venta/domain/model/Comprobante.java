package com.farmacia.fatifarma.venta.domain.model;

import lombok.*;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Comprobante {
    private Long id;
    private String tipoComprobante;
    private String serieNumero;
    private String rucFactura;
    private String razonSocialFactura;
    private LocalDateTime fechaEmision;
}
