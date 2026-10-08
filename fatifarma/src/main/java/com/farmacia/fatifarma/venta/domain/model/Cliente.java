package com.farmacia.fatifarma.venta.domain.model;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Cliente {
    private Long id;
    private String tipoDocumento;
    private String numeroDocumento;
    private String nombreCompleto;
}
