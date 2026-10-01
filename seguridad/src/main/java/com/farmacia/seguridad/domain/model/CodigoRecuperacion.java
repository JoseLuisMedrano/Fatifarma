package com.farmacia.seguridad.domain.model;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CodigoRecuperacion {
    private Long id;
    private String email;
    private String codigoHash;
    private LocalDateTime expiraEn;
    private int intentosFallidos;
}
