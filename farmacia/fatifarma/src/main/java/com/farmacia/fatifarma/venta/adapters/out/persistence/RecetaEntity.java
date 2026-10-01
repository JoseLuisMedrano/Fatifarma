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

    @Column(name = "medico_nombre",nullable = false)
    private String medicoNombre;

    @Column(name = "tipo_colegiatura", nullable = false, length = 10)
    private String tipoColegiatura;

    @Column(name = "medico_colegiatura", nullable = false, length = 50)
    private String medicoColegiatura;

    @Column(name = "medico_rne", length = 50)
    private String medicoRne;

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
