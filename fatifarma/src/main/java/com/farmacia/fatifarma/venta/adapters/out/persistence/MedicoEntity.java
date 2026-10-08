package com.farmacia.fatifarma.venta.adapters.out.persistence;

import jakarta.persistence.*;
import lombok.*;

/**
 * Medico que firma una receta. Antes nombre, colegiatura y tipo vivian en recetas,
 * lo que rompia la 3FN: esos datos dependen del medico, no de la receta, asi que se
 * repetian en cada receta que el mismo medico emitia.
 *
 * rne es la clave natural cuando consta; la pareja (nombre, colegiatura, tipo) tambien
 * es clave candidata para los medicos sin RNE registrado.
 */
@Entity
@Table(name = "medicos", uniqueConstraints = {
        @UniqueConstraint(name = "uk_medicos_rne", columnNames = "rne"),
        @UniqueConstraint(name = "uk_medicos_identidad",
                columnNames = {"nombre", "colegiatura", "tipo_colegiatura"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MedicoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 20)
    private String rne;

    @Column(nullable = false, length = 150)
    private String nombre;

    @Column(nullable = false, length = 50)
    private String colegiatura;

    @Column(name = "tipo_colegiatura", nullable = false, length = 10)
    private String tipoColegiatura;
}