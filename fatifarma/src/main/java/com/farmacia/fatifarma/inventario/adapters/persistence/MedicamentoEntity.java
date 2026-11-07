package com.farmacia.fatifarma.inventario.adapters.persistence;

import com.farmacia.fatifarma.inventario.domain.model.TipoMedicamento;
import jakarta.persistence.*;
import lombok.*;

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
    @Column(name = "tipo", nullable = false, columnDefinition = "varchar(20)")
    private TipoMedicamento tipo;

    @Column(name = "laboratorio", nullable = false, length = 150)
    private String laboratorio;
}
