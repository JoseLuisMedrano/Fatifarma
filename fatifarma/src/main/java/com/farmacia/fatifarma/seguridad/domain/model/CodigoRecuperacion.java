package com.farmacia.fatifarma.seguridad.domain.model;
import java.time.LocalDateTime;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CodigoRecuperacion {
    private Long id;
    private Usuario usuario;
    private String codigo;
    private LocalDateTime fechaExpiracion;
    private boolean utilizado;

}
