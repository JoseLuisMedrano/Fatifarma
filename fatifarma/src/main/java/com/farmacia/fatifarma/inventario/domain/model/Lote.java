package com.farmacia.fatifarma.inventario.domain.model;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Lote {
    private Long id;
    private Producto producto;
    private Sucursal sucursal;
    private Proveedor proveedor;
    private String codigoLote;
    private Integer cantidad;
    private BigDecimal precioVenta;
    private BigDecimal precioBlister;
    private BigDecimal precioCaja;
    private LocalDate fechaVencimiento;
    private String usuarioRegistro;
    private String ubicacionAnaquel;
}
