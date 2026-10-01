package com.farmacia.fatifarma.venta.domain.model;

import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Receta {
    private Long id;
    private Cliente cliente;
    private String recetaNumero;
    private String medicoNombre;
    private String tipoColegiatura;
    private String medicoColegiatura;
    private String medicoRne;
    private LocalDate fechaEmision;
    private LocalDate fechaVigencia;
    private String recetaFotocopiadaBase64;
    private LocalDateTime fechaRegistroSistema;
}
