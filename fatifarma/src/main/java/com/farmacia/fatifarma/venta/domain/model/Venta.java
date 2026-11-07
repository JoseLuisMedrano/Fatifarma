package com.farmacia.fatifarma.venta.domain.model;

import com.farmacia.fatifarma.inventario.domain.model.Sucursal;
import com.farmacia.fatifarma.seguridad.domain.model.Usuario;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Venta {
    private Long  id;
    private Usuario usuario;
    private Sucursal sucursal;
    private Cliente cliente;
    private Receta receta;
    private Comprobante comprobante;
    private List<DetalleVenta> detalles;
    private String tipoVenta;
    private LocalDateTime fechaVenta;
    @JsonProperty("total")
    private BigDecimal Total;
    private String metodoPago;
}
