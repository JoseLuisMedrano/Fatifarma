package com.farmacia.fatifarma.inventario.adapters.persistence;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "productos")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductoEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "categoria_id", nullable = false)
    private CategoriaEntity categoria;

    @Column(nullable = false)
    private String nombre;

    @Column(name = "forma_farmaceutica", length = 100)
    private String formaFarmaceutica;

    @Column(length = 150)
    private String presentacion;

    @Column(name = "unidad_inventario", nullable = false, length = 50)
    private String unidadInventario;

    @Column(name = "unidad_stock", nullable = false, length = 50)
    private String unidadStock;

    @Column(name = "unidades_por_blister")
    private Integer unidadesPorBlister;

    @Column(name = "unidades_por_caja")
    private Integer unidadesPorCaja;

    @Column(name = "stock_minimo", nullable = false)
    private Integer stockMinimo;

    @Column(name = "fiscalizado_digemid", nullable = false)
    private Boolean fiscalizadoDigemid;

    @Column(name = "registro_sanitario", length = 100)
    private String registroSanitario;

    @Column(name = "codigo_medicamento", unique = true, length = 100)
    private String codigoMedicamento;

    @OneToOne(mappedBy = "producto", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private MedicamentoEntity medicamento;
}
