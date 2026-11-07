package com.farmacia.fatifarma.venta.adapters.out.persistence;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.*;

@Entity
@Table(name = "detalle_ventas")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DetalleVentaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "lote_id", nullable = false)
    private Long loteId;

    @Column(name = "producto_nombre", nullable = false)
    private String productoNombre;

    @Column(nullable = false)
    private Integer cantidad;

    @Column(name = "precio_unitario", nullable = false, precision = 12, scale = 2)
    private BigDecimal precioUnitario;

    @Column(name = "presentacion_venta", length = 20)
    private String presentacionVenta;

    @Column(name = "unidades_por_presentacion")
    private Integer unidadesPorPresentacion;

    /**
     * Dueño de la FK venta_id. detalle_ventas.venta_id es NOT NULL y solo puede
     * rellenarlo la cabecera: con un @OneToMany + @JoinColumn en la venta, Hibernate
     * insertaba la linea sin esa columna y MySQL rechazaba el INSERT.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "venta_id", nullable = false)
    private VentaEntity venta;

}
