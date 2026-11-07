package com.farmacia.fatifarma.seguridad.adapters.out.persistence;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "tokens_revocados", indexes = {
        @Index(name = "idx_token_revocado_email", columnList = "email_usuario")
}, uniqueConstraints = {
        // El jti identifica un token concreto: sin unicidad dos revocaciones del mismo
        // token serían indistinguibles y romperían la 3FN (jti no sería clave candidata).
        // Puede ser NULL en las revocaciones de ambito USUARIO, y MySQL admite varios NULL.
        @UniqueConstraint(name = "uk_token_revocado_jti", columnNames = "jti")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TokenRevocadoEntity {

    public static final String AMBITO_TOKEN = "TOKEN";
    public static final String AMBITO_USUARIO = "USUARIO";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Solo presente en el ambito TOKEN: identifica un token concreto
    @Column(name = "jti", length = 36)
    private String jti;

    @Column(name = "email_usuario", nullable = false, length = 255)
    private String emailUsuario;

    @Column(name = "ambito", nullable = false, length = 10)
    private String ambito;

    // Epoch millis para evitar dependencias de zona horaria al comparar con el JWT
    @Column(name = "expira_en_ms", nullable = false)
    private long expiraEnMs;

    @Column(name = "revocado_en_ms", nullable = false)
    private long revocadoEnMs;
}