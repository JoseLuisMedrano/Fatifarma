package com.farmacia.fatifarma.inventario.adapters.persistence;

import com.farmacia.fatifarma.inventario.domain.model.TipoMedicamento;
import jakarta.persistence.*;
import lombok.*;

/**
 * Detalle farmaceutico de un producto. Todos los productos tienen esta fila
 * asociada: un producto sin fila significa que no es un medicamento y por lo
 * tanto no aplica clasificarlo como generico o de marca.
 *
 * El borrado en cascada replica el criterio ya usado por fk_lotes_producto:
 * al eliminarse el producto, su detalle farmaceutico no debe quedar huerfano.
 */
@Entity
@Table(
        name = "medicamentos",
        uniqueConstraints = @UniqueConstraint(name = "uk_medicamentos_producto", columnNames = "producto_id")
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MedicamentoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "producto_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_medicamentos_producto")
    )
    private ProductoEntity producto;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false,
            columnDefinition = "enum('GENERICO','MARCA')")
    private TipoMedicamento tipo;

    @Column(name = "laboratorio", nullable = false, length = 150)
    private String laboratorio;
}