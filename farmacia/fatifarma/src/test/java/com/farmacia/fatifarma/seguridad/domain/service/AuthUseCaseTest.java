package com.farmacia.fatifarma.seguridad.domain.service;

import com.farmacia.fatifarma.seguridad.domain.model.Usuario;
import com.farmacia.fatifarma.seguridad.ports.out.PasswordEncoderOutputPort;
import com.farmacia.fatifarma.seguridad.ports.out.TokenOutputPort;
import com.farmacia.fatifarma.seguridad.ports.out.UsuarioOutputPort;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthUseCaseTest {

    @Test
    void loginDebeValidarLaPasswordConMatches() {
        UsuarioOutputPort usuarioOutputPort = mock(UsuarioOutputPort.class);
        PasswordEncoderOutputPort passwordEncoderOutputPort = mock(PasswordEncoderOutputPort.class);
        TokenOutputPort tokenOutputPort = mock(TokenOutputPort.class);

        Usuario usuario = new Usuario();
        usuario.setEmail("admin@farmacia.com");
        usuario.setPassword("$2a$10$encodedHashExample");

        when(usuarioOutputPort.buscarPorEmail("admin@farmacia.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoderOutputPort.matches("Clave123!", "$2a$10$encodedHashExample")).thenReturn(true);
        when(tokenOutputPort.generarToken(usuario)).thenReturn("jwt-token");

        AuthUseCase authUseCase = new AuthUseCase(usuarioOutputPort, passwordEncoderOutputPort, tokenOutputPort);

        String token = authUseCase.login("admin@farmacia.com", "Clave123!");

        assertEquals("jwt-token", token);
    }
}
