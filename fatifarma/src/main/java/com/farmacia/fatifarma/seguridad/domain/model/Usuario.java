package com.farmacia.fatifarma.seguridad.domain.model;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Usuario {
    private Long id;
    private Rol rol;
    private String nombre;
    private String email;
    private String password;
}
