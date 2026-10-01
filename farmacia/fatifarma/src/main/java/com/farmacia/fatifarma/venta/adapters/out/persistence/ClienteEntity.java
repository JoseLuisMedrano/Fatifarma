package com.farmacia.fatifarma.venta.adapters.out.persistence;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name="cliente")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClienteEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name="tipo_documento",nullable = false,length = 20)
    private String tipoDocumento;

    @Column(name = "numero_documento",nullable = false,unique = true,length = 20)
    private String numeroDocumento;

    @Column(name = "nombre_completo",nullable = false)
    private String nombreCompleto;
}
