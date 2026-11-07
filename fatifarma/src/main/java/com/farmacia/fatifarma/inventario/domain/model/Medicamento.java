package com.farmacia.fatifarma.inventario.domain.model;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Medicamento {
    private Long id;
    private Producto producto;
    private TipoMedicamento tipo;
    private String laboratorio;
}