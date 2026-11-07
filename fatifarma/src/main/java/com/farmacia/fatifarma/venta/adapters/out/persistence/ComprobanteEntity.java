package com.farmacia.fatifarma.venta.adapters.out.persistence;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.*;

@Entity
@Table(name = "comprobantes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ComprobanteEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tipo_comprobante", nullable = false, length = 20)
    private String tipoComprobante; // BOLETA o FACTURA

    @Column(name = "serie_numero", nullable = false, unique = true, length = 50)
    private String serieNumero;

    /**
 * Cada comprobante es exactamente una factura o una boleta. Los detalles viven en
 * tablas propias cuya clave primaria es el id del comprobante: la factura guarda RUC y
 * razon social, la boleta no tiene datos propios. El detalle se guarda despues que el
 * comprobante, cuando ya existe su id. Asi comprobantes no arrastra columnas que solo
 * aplican a un tipo de comprobante.
 */
    @OneToOne(mappedBy = "comprobante", fetch = FetchType.LAZY)
    private FacturaEntity factura;

    @OneToOne(mappedBy = "comprobante", fetch = FetchType.LAZY)
    private BoletaEntity boleta;

    @Column(name = "fecha_emision", nullable = false)
    private LocalDateTime fechaEmision;
}