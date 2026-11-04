package com.farmacia.fatifarma.seguridad.domain.service;

import com.farmacia.fatifarma.seguridad.adapters.out.security.LoginAttemptService;
import com.farmacia.fatifarma.seguridad.domain.model.CodigoRecuperacion;
import com.farmacia.fatifarma.seguridad.domain.model.Actor;
import com.farmacia.fatifarma.seguridad.domain.model.ResultadoLogin;
import com.farmacia.fatifarma.seguridad.domain.model.Rol;
import com.farmacia.fatifarma.seguridad.domain.model.Usuario;
import com.farmacia.fatifarma.seguridad.ports.out.CodigoRecuperacionOutputPort;
import com.farmacia.fatifarma.seguridad.ports.out.PasswordEncoderOutputPort;
import com.farmacia.fatifarma.seguridad.ports.out.TokenOutputPort;
import com.farmacia.fatifarma.seguridad.ports.out.TokenRevocadoOutputPort;
import com.farmacia.fatifarma.seguridad.ports.out.UsuarioOutputPort;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthUseCaseTest {

    private static final int MAX_INTENTOS = 5;
    private static final String EMAIL = "admin@fatifarma.com";
    private static final String HASH = "$2a$10$encodedHashExample";
    private static final long DURACION_SESION = 3_600_000L;

    private final UsuarioOutputPort usuarioOutputPort = mock(UsuarioOutputPort.class);
    private final PasswordEncoderOutputPort passwordEncoderOutputPort = mock(PasswordEncoderOutputPort.class);
    private final TokenOutputPort tokenOutputPort = mock(TokenOutputPort.class);
    private final CodigoRecuperacionOutputPort codigoRecuperacionOutputPort = mock(CodigoRecuperacionOutputPort.class);
    private final TokenRevocadoOutputPort tokenRevocadoOutputPort = mock(TokenRevocadoOutputPort.class);
    private final LoginAttemptService loginAttemptService =
            new LoginAttemptService(MAX_INTENTOS, Duration.ofMinutes(15), MAX_INTENTOS, Duration.ofMinutes(15));

    private final AuthUseCase authUseCase = new AuthUseCase(usuarioOutputPort, passwordEncoderOutputPort,
            tokenOutputPort, codigoRecuperacionOutputPort, loginAttemptService, tokenRevocadoOutputPort,
            DURACION_SESION);

    private Usuario usuarioRegistrado() {
        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setEmail(EMAIL);
        usuario.setNombre("Ana Perez");
        usuario.setPassword(HASH);
        return usuario;
    }

    private void tokenEmitido() {
        when(tokenOutputPort.generarToken(any())).thenReturn(
                com.farmacia.fatifarma.seguridad.domain.model.TokenEmitido.builder()
                        .token("jwt-firmado")
                        .jti("jti-1234")
                        .expiraEnEpochMillis(System.currentTimeMillis() + DURACION_SESION)
                        .build());
    }

    @Test
    void elPrimerRegistroEsPropietarioAunqueElClienteSoliciteOtroRol() {
        Usuario solicitud = new Usuario();
        solicitud.setEmail("nuevo@fatifarma.com");
        solicitud.setNombre("Nuevo Usuario");
        solicitud.setPassword("Clave123!");
        solicitud.setRol(Rol.builder().id(1L).nombrerol("PROPIETARIO").build());
        when(usuarioOutputPort.contarUsuarios()).thenReturn(0L);
        when(passwordEncoderOutputPort.encode("Clave123!")).thenReturn(HASH);
        when(usuarioOutputPort.guardar(any())).thenAnswer(invocacion -> invocacion.getArgument(0));

        Usuario guardado = authUseCase.registrarUsuario(solicitud);

        assertEquals("PROPIETARIO", guardado.getRol().getNombrerol());

        ArgumentCaptor<Usuario> capturado = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioOutputPort).guardar(capturado.capture());
        assertEquals("PROPIETARIO", capturado.getValue().getRol().getNombrerol());
    }

    @Test
    void losRegistrosPosterioresNacenComoTecnicaAunqueElClienteSolicitePropietario() {
        Usuario solicitud = new Usuario();
        solicitud.setEmail("nuevo@fatifarma.com");
        solicitud.setNombre("Nuevo Usuario");
        solicitud.setPassword("Clave123!");
        solicitud.setRol(Rol.builder().nombrerol("PROPIETARIO").build());
        when(usuarioOutputPort.contarUsuarios()).thenReturn(1L);
        when(passwordEncoderOutputPort.encode("Clave123!")).thenReturn(HASH);
        when(usuarioOutputPort.guardar(any())).thenAnswer(invocacion -> invocacion.getArgument(0));

        Usuario guardado = authUseCase.registrarUsuario(solicitud);

        assertEquals("TECNICA", guardado.getRol().getNombrerol());
    }

    @Test
    void propietarioPuedeCambiarElRolDeOtroUsuarioYRevocaSuSesion() {
        Actor propietario = new Actor(1L, EMAIL, Actor.ROL_PROPIETARIO);
        Usuario tecnica = Usuario.builder()
                .id(2L)
                .nombre("Técnica")
                .email("tecnica@fatifarma.com")
                .password(HASH)
                .rol(Rol.builder().nombrerol(Actor.ROL_TECNICA).build())
                .build();
        when(usuarioOutputPort.buscarPorId(2L)).thenReturn(Optional.of(tecnica));
        when(usuarioOutputPort.guardar(any())).thenAnswer(invocacion -> invocacion.getArgument(0));

        Usuario actualizado = authUseCase.cambiarRol(propietario, 2L, Actor.ROL_FARMACEUTICO);

        assertEquals(Actor.ROL_FARMACEUTICO, actualizado.getRol().getNombrerol());
        verify(tokenRevocadoOutputPort).revocarTodosLosTokensDe(
                eq("tecnica@fatifarma.com"), anyLong());
    }

    @Test
    void propietarioNoPuedeQuitarseSuPropioRol() {
        Actor propietario = new Actor(1L, EMAIL, Actor.ROL_PROPIETARIO);
        Usuario cuenta = Usuario.builder()
                .id(1L)
                .email(EMAIL)
                .rol(Rol.builder().nombrerol(Actor.ROL_PROPIETARIO).build())
                .build();
        when(usuarioOutputPort.buscarPorId(1L)).thenReturn(Optional.of(cuenta));

        assertThrows(IllegalArgumentException.class,
                () -> authUseCase.cambiarRol(propietario, 1L, Actor.ROL_TECNICA));
        verify(usuarioOutputPort, never()).guardar(any());
    }

    @Test
    void noPermiteDejarAlSistemaSinPropietario() {
        Actor propietario = new Actor(1L, EMAIL, Actor.ROL_PROPIETARIO);
        Usuario cuenta = Usuario.builder()
                .id(2L)
                .email("otro@fatifarma.com")
                .rol(Rol.builder().nombrerol(Actor.ROL_PROPIETARIO).build())
                .build();
        when(usuarioOutputPort.buscarPorId(2L)).thenReturn(Optional.of(cuenta));
        when(usuarioOutputPort.contarPorRol(Actor.ROL_PROPIETARIO)).thenReturn(1L);

        assertThrows(IllegalArgumentException.class,
                () -> authUseCase.cambiarRol(propietario, 2L, Actor.ROL_TECNICA));
        verify(usuarioOutputPort, never()).guardar(any());
    }

    @Test
    void soloElPropietarioPuedeConsultarLasCuentas() {
        Actor tecnica = new Actor(2L, "tecnica@fatifarma.com", Actor.ROL_TECNICA);

        assertThrows(com.farmacia.fatifarma.seguridad.domain.model.AccesoDenegadoException.class,
                () -> authUseCase.listarUsuarios(tecnica));
        verify(usuarioOutputPort, never()).listarTodos();
    }

    @Test
    void loginDevuelveElTokenYLosDatosDelUsuario() {
        Usuario usuario = usuarioRegistrado();
        when(usuarioOutputPort.buscarPorEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(passwordEncoderOutputPort.matches("Clave123!", HASH)).thenReturn(true);
        tokenEmitido();

        ResultadoLogin resultado = authUseCase.login(EMAIL, "Clave123!");

        assertEquals("jwt-firmado", resultado.getEmitido().getToken());
        assertEquals("jti-1234", resultado.getEmitido().getJti());
        assertEquals(EMAIL, resultado.getDatos().get("usuario") instanceof java.util.Map
                ? ((java.util.Map<?, ?>) resultado.getDatos().get("usuario")).get("email")
                : null);
    }

    @Test
    void loginNoExponeElTokenEnElCuerpoDeLaRespuesta() {
        Usuario usuario = usuarioRegistrado();
        when(usuarioOutputPort.buscarPorEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(passwordEncoderOutputPort.matches("Clave123!", HASH)).thenReturn(true);
        tokenEmitido();

        ResultadoLogin resultado = authUseCase.login(EMAIL, "Clave123!");

        assertFalse(resultado.getDatos().containsKey("token"),
                "el token no debe viajar en el cuerpo: solo en cookie HttpOnly");
    }

    @Test
    void cerrarSesionRevocaElTokenIndicado() {
        authUseCase.cerrarSesion("jti-1234", EMAIL, 999L);

        verify(tokenRevocadoOutputPort).revocarToken("jti-1234", EMAIL, 999L);
    }

    @Test
    void cerrarSesionSinIdentificadorNoRevoca() {
        authUseCase.cerrarSesion(null, EMAIL, 999L);
        authUseCase.cerrarSesion("  ", EMAIL, 999L);

        verify(tokenRevocadoOutputPort, never()).revocarToken(anyString(), anyString(), org.mockito.ArgumentMatchers.anyLong());
    }

    @Test
    void cambiarLaContrasenaRevocaTodasLasSesionesPrevias() {
        Usuario usuario = usuarioRegistrado();
        CodigoRecuperacion codigoValido = CodigoRecuperacion.builder()
                .usuario(usuario)
                .codigo("123456")
                .fechaExpiracion(LocalDateTime.now().plusMinutes(10))
                .utilizado(false)
                .build();

        when(usuarioOutputPort.buscarPorEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(codigoRecuperacionOutputPort.buscarActivo(any(), anyString())).thenReturn(Optional.of(codigoValido));
        when(passwordEncoderOutputPort.encode("NuevaClave1!")).thenReturn("$2a$10$hashNuevo");

        authUseCase.restablecerContrasena(EMAIL, "123456", "NuevaClave1!");

        verify(tokenRevocadoOutputPort).revocarTodosLosTokensDe(
                org.mockito.ArgumentMatchers.eq(EMAIL), org.mockito.ArgumentMatchers.anyLong());
    }

    @Test
    void loginDebeBloquearTrasCincoIntentosFallidos() {
        Usuario usuario = usuarioRegistrado();
        when(usuarioOutputPort.buscarPorEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(passwordEncoderOutputPort.matches(anyString(), anyString())).thenReturn(false);

        for (int i = 0; i < MAX_INTENTOS; i++) {
            String claveIncorrecta = "ClaveIncorrecta" + i;
            assertThrows(IllegalArgumentException.class, () -> authUseCase.login(EMAIL, claveIncorrecta));
        }

        assertTrue(loginAttemptService.isBlocked(EMAIL));
    }

    @Test
    void cuentaBloqueadaRechazaElLoginAunqueLaContrasenaSeaCorrecta() {
        Usuario usuario = usuarioRegistrado();
        when(usuarioOutputPort.buscarPorEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(passwordEncoderOutputPort.matches(anyString(), anyString())).thenReturn(false);

        for (int i = 0; i < MAX_INTENTOS; i++) {
            String claveIncorrecta = "ClaveIncorrecta" + i;
            assertThrows(IllegalArgumentException.class, () -> authUseCase.login(EMAIL, claveIncorrecta));
        }

        when(passwordEncoderOutputPort.matches("Clave123!", HASH)).thenReturn(true);
        tokenEmitido();

        assertThrows(CuentaBloqueadaException.class, () -> authUseCase.login(EMAIL, "Clave123!"));
        verify(tokenOutputPort, never()).generarToken(any());
    }

    @Test
    void loginExitosoReiniciaElContadorDeIntentos() {
        Usuario usuario = usuarioRegistrado();
        when(usuarioOutputPort.buscarPorEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(passwordEncoderOutputPort.matches(anyString(), anyString())).thenReturn(false);
        when(passwordEncoderOutputPort.matches("Clave123!", HASH)).thenReturn(true);
        tokenEmitido();

        for (int i = 0; i < MAX_INTENTOS - 1; i++) {
            String claveIncorrecta = "ClaveIncorrecta" + i;
            assertThrows(IllegalArgumentException.class, () -> authUseCase.login(EMAIL, claveIncorrecta));
        }

        authUseCase.login(EMAIL, "Clave123!");

        when(passwordEncoderOutputPort.matches(anyString(), anyString())).thenReturn(false);
        for (int i = 0; i < MAX_INTENTOS - 1; i++) {
            String claveIncorrecta = "ClaveIncorrecta" + i;
            assertThrows(IllegalArgumentException.class, () -> authUseCase.login(EMAIL, claveIncorrecta));
        }

        assertFalse(loginAttemptService.isBlocked(EMAIL), "un login exitoso debe reiniciar el contador");
    }

    @Test
    void loginRegistraIntentoFallidoCuandoElUsuarioNoExiste() {
        when(usuarioOutputPort.buscarPorEmail(EMAIL)).thenReturn(Optional.empty());

        for (int i = 0; i < MAX_INTENTOS; i++) {
            String claveIncorrecta = "ClaveIncorrecta" + i;
            assertThrows(IllegalArgumentException.class, () -> authUseCase.login(EMAIL, claveIncorrecta));
        }

        assertThrows(CuentaBloqueadaException.class, () -> authUseCase.login(EMAIL, "Clave123!"));
    }

    @Test
    void codigoDeRecuperacionInvalidoSeBloqueaTrasCincoIntentos() {
        Usuario usuario = usuarioRegistrado();
        when(usuarioOutputPort.buscarPorEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(codigoRecuperacionOutputPort.buscarActivo(any(), anyString())).thenReturn(Optional.empty());

        for (int i = 0; i < MAX_INTENTOS; i++) {
            assertThrows(IllegalArgumentException.class,
                    () -> authUseCase.restablecerContrasena(EMAIL, "000000", "NuevaClave1!"));
        }

        assertTrue(loginAttemptService.isRecoveryCodeBlocked(EMAIL));
        assertThrows(CuentaBloqueadaException.class,
                () -> authUseCase.restablecerContrasena(EMAIL, "000000", "NuevaClave1!"));
        verify(usuarioOutputPort, never()).guardar(any());
    }

    @Test
    void codigoDeRecuperacionValidoReiniciaElContador() {
        Usuario usuario = usuarioRegistrado();
        CodigoRecuperacion codigoValido = CodigoRecuperacion.builder()
                .usuario(usuario)
                .codigo("123456")
                .fechaExpiracion(LocalDateTime.now().plusMinutes(10))
                .utilizado(false)
                .build();

        when(usuarioOutputPort.buscarPorEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(codigoRecuperacionOutputPort.buscarActivo(any(), anyString())).thenReturn(Optional.empty());
        when(passwordEncoderOutputPort.encode("NuevaClave1!")).thenReturn("$2a$10$hashNuevo");

        for (int i = 0; i < MAX_INTENTOS - 1; i++) {
            assertThrows(IllegalArgumentException.class,
                    () -> authUseCase.restablecerContrasena(EMAIL, "000000", "NuevaClave1!"));
        }
        assertFalse(loginAttemptService.isRecoveryCodeBlocked(EMAIL));

        when(codigoRecuperacionOutputPort.buscarActivo(any(), anyString())).thenReturn(Optional.of(codigoValido));
        authUseCase.restablecerContrasena(EMAIL, "123456", "NuevaClave1!");

        assertTrue(codigoValido.isUtilizado(), "el codigo debe quedar marcado como utilizado");
        assertFalse(loginAttemptService.isRecoveryCodeBlocked(EMAIL), "un codigo valido debe reiniciar el contador");
    }
}