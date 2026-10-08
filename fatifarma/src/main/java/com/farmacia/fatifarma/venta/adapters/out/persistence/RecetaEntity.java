package com.farmacia.fatifarma.venta.adapters.out.persistence;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "recetas")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecetaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id", nullable = false)
    private ClienteEntity cliente;

    @Column(name = "receta_numero", nullable = false,unique = true,length = 100)
    private String recetaNumero;

    /**
     * Nombre, colegiatura y tipo pertenecen al medico, no a la receta: un mismo medico
     * firma muchas recetas y repetir sus datos en cada fila rompia la 3FN. Opcional
     * porque la validacion solo exige el nombre del medico, no su RNE.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "medico_id")
    private MedicoEntity medico;

    @Column(name = "fecha_emision", nullable = false)
    private LocalDate fechaEmision;

    @Column(name = "fecha_vigencia", nullable = true) // Permite valores NULL
    private LocalDate fechaVigencia;

    @Lob
    @Column(name = "receta_fotocopiada_base64", columnDefinition = "LONGTEXT")
    private String recetaFotocopiadaBase64;

    @Column(name = "fecha_registro_sistema", nullable = false)
    private LocalDateTime fechaRegistroSistema;
}
