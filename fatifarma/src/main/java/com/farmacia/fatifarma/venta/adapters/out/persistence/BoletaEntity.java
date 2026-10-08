package com.farmacia.fatifarma.venta.adapters.out.persistence;

import jakarta.persistence.*;
import lombok.*;

/**
 * Detalle 1:1 de la boleta. No tiene atributos propios: la boleta se identifica por su
 * comprobante y no lleva RUC ni razon social del emisor, asi que copiar esos datos
 * desde comprobantes solo generaria duplicados.
 */
@Entity
@Table(name = "boletas")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BoletaEntity {

    @Id
    @Column(name = "comprobante_id")
    private Long comprobanteId;

    // La clave primaria es a la vez la FK al comprobante, asi que la columna no se escribe
    // desde aqui: la asigna el id que el comprobante ya tiene en la base.
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "comprobante_id", insertable = false, updatable = false)
    private ComprobanteEntity comprobante;
}