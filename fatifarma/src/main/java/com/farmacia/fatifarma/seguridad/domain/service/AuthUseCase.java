package com.farmacia.fatifarma.seguridad.domain.service;


import com.farmacia.fatifarma.seguridad.domain.model.Actor;
import com.farmacia.fatifarma.seguridad.domain.model.AccesoDenegadoException;
import com.farmacia.fatifarma.seguridad.domain.model.Rol;
import com.farmacia.fatifarma.seguridad.domain.model.Usuario;
import com.farmacia.fatifarma.seguridad.domain.model.CodigoRecuperacion;
import com.farmacia.fatifarma.seguridad.domain.model.ResultadoLogin;
import com.farmacia.fatifarma.seguridad.domain.model.SesionActual;
import com.farmacia.fatifarma.seguridad.domain.model.TokenEmitido;
import com.farmacia.fatifarma.seguridad.ports.in.SeguridadInputPort;
import com.farmacia.fatifarma.seguridad.ports.out.PasswordEncoderOutputPort;
import com.farmacia.fatifarma.seguridad.ports.out.UsuarioOutputPort;
import com.farmacia.fatifarma.seguridad.ports.out.TokenOutputPort;
import com.farmacia.fatifarma.seguridad.ports.out.CodigoRecuperacionOutputPort;
import com.farmacia.fatifarma.seguridad.ports.out.LoginAttemptOutputPort;
import com.farmacia.fatifarma.seguridad.ports.out.TokenRevocadoOutputPort;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.regex.Pattern;
import org.springframework.transaction.annotation.Transactional;

public class AuthUseCase implements SeguridadInputPort {
    private static final Pattern PASSWORD_PATTERN = Pattern.compile(
            "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[^A-Za-z0-9\\s])(?=\\S+$).{7,12}$"
    );
    private static final int ESPACIO_CODIGOS = 1_000_000;
    private static final int MAX_INTENTOS_CODIGO = 10;
    /** Formato de correo y longitudes maxima segun las columnas de la tabla usuarios. */
    private static final Pattern PATRON_EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final int MAX_EMAIL = 255;
    private static final int MAX_NOMBRE = 255;

    private final UsuarioOutputPort usuarioOutputPort;
    private final PasswordEncoderOutputPort passwordEncoderOutputPort;
    private final TokenOutputPort tokenOutputPort;
    private final CodigoRecuperacionOutputPort codigoRecuperacionOutputPort;
    private final LoginAttemptOutputPort loginAttemptOutputPort;
    private final TokenRevocadoOutputPort tokenRevocadoOutputPort;
    private final long duracionSesionMs;
    private final Random random = new Random();

    public AuthUseCase(UsuarioOutputPort usuarioOutputPort, PasswordEncoderOutputPort passwordEncoderOutputPort,
                       TokenOutputPort tokenOutputPort, CodigoRecuperacionOutputPort codigoRecuperacionOutputPort,
                       LoginAttemptOutputPort loginAttemptOutputPort, TokenRevocadoOutputPort tokenRevocadoOutputPort,
                       long duracionSesionMs) {
        this.usuarioOutputPort = usuarioOutputPort;
        this.passwordEncoderOutputPort = passwordEncoderOutputPort;
        this.tokenOutputPort = tokenOutputPort;
        this.codigoRecuperacionOutputPort = codigoRecuperacionOutputPort;
        this.loginAttemptOutputPort = loginAttemptOutputPort;
        this.tokenRevocadoOutputPort = tokenRevocadoOutputPort;
        this.duracionSesionMs = duracionSesionMs;
    }

    @Override
    @Transactional
    public Usuario registrarUsuario(Usuario usuario) {
        if (usuario == null) {
            throw new IllegalArgumentException("Completa los datos de la cuenta.");
        }
        String email = validarEmail(usuario.getEmail(), "El correo electrónico es obligatorio.");
        usuario.setEmail(email);
        usuario.setNombre(validarTexto(usuario.getNombre(), "El nombre", MAX_NOMBRE));
        validarContrasena(usuario.getPassword());
        usuarioOutputPort.bloquearGestionUsuarios();
        if (usuarioOutputPort.existePorEmail(email)) {
            throw new IllegalArgumentException("Error: El correo electrónico ya se encuentra registrado.");
        }
        String rolInicial = usuarioOutputPort.contarUsuarios() == 0
                ? Actor.ROL_PROPIETARIO
                : Actor.ROL_TECNICA;
        usuario.setRol(Rol.builder()
                .nombrerol(rolInicial)
                .build());
        usuario.setPassword(passwordEncoderOutputPort.encode(usuario.getPassword()));
        return usuarioOutputPort.guardar(usuario);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Usuario> listarUsuarios(Actor actor) {
        exigirPropietario(actor);
        return usuarioOutputPort.listarTodos();
    }

    @Override
    @Transactional
    public Usuario cambiarRol(Actor actor, Long usuarioId, String rolSolicitado) {
        exigirPropietario(actor);
        usuarioOutputPort.bloquearGestionUsuarios();
        if (usuarioId == null) {
            throw new IllegalArgumentException("El usuario indicado no es válido.");
        }

        String rol = Actor.normalizarRol(rolSolicitado);
        if (!Actor.ROL_PROPIETARIO.equals(rol)
                && !Actor.ROL_FARMACEUTICO.equals(rol)
                && !Actor.ROL_TECNICA.equals(rol)) {
            throw new IllegalArgumentException("Selecciona un rol válido.");
        }

        Usuario usuario = usuarioOutputPort.buscarPorId(usuarioId)
                .orElseThrow(() -> new java.util.NoSuchElementException("No se encontró el usuario."));
        if (usuarioId.equals(actor.getUsuarioId()) && !Actor.ROL_PROPIETARIO.equals(rol)) {
            throw new IllegalArgumentException("No puedes quitarte el rol de propietario.");
        }

        String rolActual = Actor.normalizarRol(usuario.getRol().getNombrerol());
        if (rolActual.equals(rol)) {
            return usuario;
        }
        if (Actor.ROL_PROPIETARIO.equals(rolActual)
                && !Actor.ROL_PROPIETARIO.equals(rol)
                && usuarioOutputPort.contarPorRol(Actor.ROL_PROPIETARIO) <= 1) {
            throw new IllegalArgumentException("Debe existir al menos un propietario en el sistema.");
        }

        usuario.getRol().setNombrerol(rol);
        Usuario actualizado = usuarioOutputPort.guardar(usuario);
        tokenRevocadoOutputPort.revocarTodosLosTokensDe(
                usuario.getEmail(), System.currentTimeMillis() + duracionSesionMs);
        return actualizado;
    }

    private void exigirPropietario(Actor actor) {
        if (actor == null || !actor.esPropietario()) {
            throw new AccesoDenegadoException("Solo el propietario puede gestionar los roles de usuarios.");
        }
    }
@Override
    public ResultadoLogin login(String email, String password) {
        Usuario usuario = autenticarse(validarEmail(email, "El correo electrónico es obligatorio."), password);
        TokenEmitido emitido = tokenOutputPort.generarToken(usuario);

        Map<String, Object> datos = new HashMap<>();
        datos.put("expiraEn", emitido.getExpiraEnEpochMillis());
        datos.put("usuario", Map.of(
            "id", usuario.getId(),
                "nombre", usuario.getNombre(),
                "email", usuario.getEmail(),
                "rol", usuario.getRol() != null ? usuario.getRol().getNombrerol() : "USUARIO"
        ));

        // El token NO viaja en el cuerpo: se entrega en cookie HttpOnly
        return ResultadoLogin.builder().emitido(emitido).datos(datos).build();
    }

@Override
        public String generarCodigoRecuperacion(String email) {
        String correo = validarEmail(email, "El correo es obligatorio.");
        Optional<Usuario> usuario = usuarioOutputPort.buscarPorEmail(correo);
        if (usuario.isEmpty()) {
            // No se revela si el correo esta registrado: se devuelve un codigo que no se
            // guarda, con la misma forma que el de un correo real.
            return codigoLibre();
        }
        String codigo = codigoLibre();
        codigoRecuperacionOutputPort.guardar(CodigoRecuperacion.builder()
                .usuario(usuario.get())
                .codigo(codigo)
                .fechaExpiracion(LocalDateTime.now().plusMinutes(10))
                .utilizado(false)
                .build());
        return codigo;
        }

    /**
     * Formato y longitud maxima del correo. Sin esto el servidor aceptaba cualquier texto
     * como correo: el unico filtro de formato estaba en el formulario.
     */
    private String validarEmail(String email, String mensajeVacio) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(mensajeVacio);
        }
        String limpio = email.trim();
        if (limpio.length() > MAX_EMAIL || !PATRON_EMAIL.matcher(limpio).matches()) {
            throw new IllegalArgumentException("El correo electrónico no tiene un formato válido.");
        }
        return limpio;
    }

    private String validarTexto(String valor, String campo, int maximo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(campo + " es obligatorio.");
        }
        String limpio = valor.trim();
        if (limpio.length() > maximo) {
            throw new IllegalArgumentException(campo + " no puede superar los " + maximo + " caracteres.");
        }
        return limpio;
    }

    /**
     * El codigo es clave natural unica (uk_codigo_recuperacion_codigo), asi que un
     * aleatorio que ya existe se descarta en lugar de intentar insertarlo y provocar
     * un error de integridad. El espacio es de un millon de combinaciones de 6 digitos.
     */
    private String codigoLibre() {
        for (int intento = 0; intento < MAX_INTENTOS_CODIGO; intento++) {
            String candidato = String.format("%06d", random.nextInt(ESPACIO_CODIGOS));
            if (!codigoRecuperacionOutputPort.existeCodigo(candidato)) {
                return candidato;
            }
        }
        throw new IllegalStateException("No se pudo generar un código de recuperación libre.");
    }

        @Override
        public void restablecerContrasena(String email, String codigo, String nuevaContrasena) {
        if (loginAttemptOutputPort.isRecoveryCodeBlocked(email)) {
            throw cuentaBloqueada(email, true);
        }

        Usuario usuario = usuarioOutputPort.buscarPorEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Error: El correo ingresado no pertenece al personal de la farmacia."));

        CodigoRecuperacion codigoRecuperacion = codigoRecuperacionOutputPort.buscarActivo(usuario, codigo)
                .filter(codigoGuardado -> codigoGuardado.getFechaExpiracion().isAfter(LocalDateTime.now()))
                .orElse(null);

        if (codigoRecuperacion == null) {
            loginAttemptOutputPort.recordFailedRecoveryCodeAttempt(email);
            throw new IllegalArgumentException("El código de recuperación es inválido o ha expirado.");
        }

        loginAttemptOutputPort.recordSuccessfulRecoveryCodeAttempt(email);
        validarContrasena(nuevaContrasena);
        // Sella de forma segura la nueva clave antes de guardarla en MySQL
        usuario.setPassword(passwordEncoderOutputPort.encode(nuevaContrasena));
        usuarioOutputPort.guardar(usuario);
        codigoRecuperacion.setUtilizado(true);
        codigoRecuperacionOutputPort.guardar(codigoRecuperacion);

        // Cambiar la contrasena debe expulsar al atacante: invalida cualquier sesion previa
        tokenRevocadoOutputPort.revocarTodosLosTokensDe(email, System.currentTimeMillis() + duracionSesionMs);
    }

    @Override
    public void cerrarSesion(String jti, String emailUsuario, long expiraEnMs) {
        if (jti == null || jti.isBlank()) {
            return;
        }
        tokenRevocadoOutputPort.revocarToken(jti, emailUsuario, expiraEnMs);
    }

    private void validarContrasena(String contrasena) {
        if (contrasena == null || !PASSWORD_PATTERN.matcher(contrasena).matches()) {
            throw new IllegalArgumentException(
                    "La contraseña debe tener entre 7 y 12 caracteres, incluir una mayúscula, una minúscula, un número y un carácter especial, sin espacios."
            );
        }
    }

    private Usuario autenticarse(String email, String password) {
        if (loginAttemptOutputPort.isBlocked(email)) {
            throw cuentaBloqueada(email, false);
        }

        Optional<Usuario> usuarioEncontrado = usuarioOutputPort.buscarPorEmail(email);
        if (usuarioEncontrado.isEmpty()) {
            loginAttemptOutputPort.recordFailedAttempt(email);
            throw new IllegalArgumentException("Credenciales inválidas: Usuario no encontrado.");
        }

        Usuario usuario = usuarioEncontrado.get();
        if (!passwordEncoderOutputPort.matches(password, usuario.getPassword())) {
            loginAttemptOutputPort.recordFailedAttempt(email);
            throw new IllegalArgumentException("Credenciales inválidas: Contraseña incorrecta.");
        }

        loginAttemptOutputPort.recordSuccessfulAttempt(email);
        return usuario;
    }

    private CuentaBloqueadaException cuentaBloqueada(String identificador, boolean esRecuperacion) {
        long segundos = esRecuperacion
                ? loginAttemptOutputPort.getRecoveryCodeSecondsUntilUnblock(identificador)
                : loginAttemptOutputPort.getSecondsUntilUnblock(identificador);
        long minutos = Math.max(1, (segundos + 59) / 60);
        return new CuentaBloqueadaException(
                "Cuenta bloqueada temporalmente por múltiples intentos fallidos. Intente nuevamente en "
                        + minutos + (minutos == 1 ? " minuto." : " minutos."),
                segundos
        );
    }

}
