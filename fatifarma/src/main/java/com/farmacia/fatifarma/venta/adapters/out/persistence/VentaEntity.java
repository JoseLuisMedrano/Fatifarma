package com.farmacia.fatifarma.venta.adapters.out.persistence;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.List;
import lombok.*;

@Entity
@Table(name = "ventas")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VentaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id",nullable = false)
    private Long usuarioId;

    @Column(name = "sucursal_id", nullable = false)
    private Long sucursalId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id", nullable = false)
    private ClienteEntity cliente;

    @OneToOne(cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JoinColumn(name = "receta_id", nullable = true)
    private RecetaEntity receta;

    @OneToOne(cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JoinColumn(name = "comprobante_id", nullable = false)
    private ComprobanteEntity comprobante;

    // Sin cascada: la linea es la que posee la FK venta_id (ver DetalleVentaEntity) y, con la
    // cabecera todavia sin id, cascarla hace que Hibernate intente guardar la linea antes
    // que la venta. El adaptador guarda cada linea cuando la cabecera ya existe.
    @OneToMany(mappedBy = "venta", fetch = FetchType.LAZY, orphanRemoval = true)
    private List<DetalleVentaEntity> detalles;

    @Column(name = "tipo_venta", nullable = false, length = 50)
    private String tipoVenta;

    @Column(name = "fecha_venta", nullable = false)
    private LocalDateTime fechaVenta;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal total;

    @Column(name="metodo_pago",nullable = false, length = 50)
    private String metodoPago;
}
