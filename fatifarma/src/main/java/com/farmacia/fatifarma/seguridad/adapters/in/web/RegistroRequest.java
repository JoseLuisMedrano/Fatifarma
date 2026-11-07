package com.farmacia.fatifarma.seguridad.adapters.in.web;

import com.farmacia.fatifarma.seguridad.domain.model.Usuario;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Entrada del registro. La confirmacion de la contraseña llega aqui y no dentro de Usuario:
 * es un dato de formulario que el servidor debe comprobar, no un atributo de la cuenta.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RegistroRequest {

    private String nombre;
    private String email;
    private String password;
    private String confirmarPassword;

    public Usuario aUsuario() {
        return Usuario.builder()
                .nombre(nombre)
                .email(email)
                .password(password)
                .build();
    }

    public boolean confirmarCoincide() {
        return password != null && password.equals(confirmarPassword);
    }
}