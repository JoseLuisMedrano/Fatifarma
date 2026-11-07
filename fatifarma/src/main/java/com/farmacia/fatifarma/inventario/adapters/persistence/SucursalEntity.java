package com.farmacia.fatifarma.inventario.adapters.persistence;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "sucursales")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SucursalEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nombre_sucursal", nullable = false, unique = true, length = 100)
    private String nombreSucursal; // 'FATIFARMA_ATE_CENTRAL', 'FATIFARMA_ATE_PRINCIPAL'
}
