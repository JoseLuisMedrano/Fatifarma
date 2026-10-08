package com.farmacia.fatifarma.inventario.domain.model;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Producto {
    private Long id;
    private Categoria categoria;
    private String nombre;
    private String formaFarmaceutica;
    private String presentacion;
    private String unidadInventario;
    private String unidadStock;
    private Integer unidadesPorBlister;
    private Integer unidadesPorCaja;
    private Integer stockMinimo;
    private Boolean fiscalizadoDigemid;
    private String registroSanitario;
    private String codigoMedicamento;
    private TipoMedicamento tipoMedicamento;
    private String laboratorio;

}
