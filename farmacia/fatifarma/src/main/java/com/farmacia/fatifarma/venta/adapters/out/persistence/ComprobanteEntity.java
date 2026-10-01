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

    @Column(name = "ruc_factura", length = 11)
    private String rucFactura;

    @Column(name = "razon_social_factura")
    private String razonSocialFactura;

    @Column(name = "fecha_emision", nullable = false)
    private LocalDateTime fechaEmision;
}
