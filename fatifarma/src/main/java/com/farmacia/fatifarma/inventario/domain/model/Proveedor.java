package com.farmacia.fatifarma.inventario.domain.model;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Proveedor {
    private Long id;
    private String ruc;
    private String razonsocial;
    private String telefono;
    private String email;
}
