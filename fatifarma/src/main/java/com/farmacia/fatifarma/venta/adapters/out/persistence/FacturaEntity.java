package com.farmacia.fatifarma.venta.adapters.out.persistence;

import jakarta.persistence.*;
import lombok.*;

/**
 * Detalle 1:1 de la factura. El comprobante guarda el tipo, la serie y la fecha; la
 * identidad del emisor (RUC y razon social) solo existe cuando el comprobante es una
 * factura, asi que no puede convivir en comprobantes sin dejar NULLs sin sentido en
 * cada boleta.
 *
 * No hay clave unica del emisor: una misma empresa puede recibir varias facturas y
 * cada comprobante conserva la suya.
 */
@Entity
@Table(name = "facturas")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FacturaEntity {

    @Id
    @Column(name = "comprobante_id")
    private Long comprobanteId;

    @Column(nullable = false, length = 11)
    private String ruc;

    @Column(name = "razon_social", nullable = false, length = 255)
    private String razonSocial;

    // La clave primaria es a la vez la FK al comprobante, asi que la columna no se escribe
    // desde aqui: la asigna el id que el comprobante ya tiene en la base.
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "comprobante_id", insertable = false, updatable = false)
    private ComprobanteEntity comprobante;
}