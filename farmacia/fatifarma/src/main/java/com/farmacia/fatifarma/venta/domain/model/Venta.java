package com.farmacia.fatifarma.venta.domain.model;

import com.farmacia.fatifarma.inventario.domain.model.Sucursal;
import com.farmacia.fatifarma.seguridad.domain.model.Usuario;
import lombok.*;
import java.time.LocalDateTime;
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
    private Double Total;
    private String metodoPago;
}
