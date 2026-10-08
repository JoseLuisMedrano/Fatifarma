package com.farmacia.fatifarma.seguridad.adapters.out.persistence;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.*;

@Entity
@Table(name = "codigos_recuperacion", uniqueConstraints = {
        // El codigo es la clave natural que el usuario teclea: sin unicidad dos personas
        // podrian recibir el mismo y canjear el recovery del otro.
        @UniqueConstraint(name = "uk_codigo_recuperacion_codigo", columnNames = "codigo")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CodigoRecuperacionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    private UsuarioEntity usuario;

    @Column(nullable = false, length = 6)
    private String codigo;

    @Column(name = "fecha_expiracion", nullable = false)
    private LocalDateTime fechaExpiracion;

    @Column(nullable = false)
    private boolean utilizado;
}
