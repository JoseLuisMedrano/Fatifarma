package com.farmacia.fatifarma.seguridad.domain.service;


import com.farmacia.fatifarma.seguridad.domain.model.Usuario;
import com.farmacia.fatifarma.seguridad.domain.model.CodigoRecuperacion;
import com.farmacia.fatifarma.seguridad.ports.in.SeguridadInputPort;
import com.farmacia.fatifarma.seguridad.ports.out.PasswordEncoderOutputPort;
import com.farmacia.fatifarma.seguridad.ports.out.UsuarioOutputPort;
import com.farmacia.fatifarma.seguridad.ports.out.TokenOutputPort;
import com.farmacia.fatifarma.seguridad.ports.out.CodigoRecuperacionOutputPort;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.regex.Pattern;

public class AuthUseCase implements SeguridadInputPort {
    private static final Pattern PASSWORD_PATTERN = Pattern.compile(
            "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[^A-Za-z0-9\\s])(?=\\S+$).{7,12}$"
    );

    private final UsuarioOutputPort usuarioOutputPort;
    private final PasswordEncoderOutputPort passwordEncoderOutputPort;
    private final TokenOutputPort tokenOutputPort;
    private final CodigoRecuperacionOutputPort codigoRecuperacionOutputPort;
    private final Random random = new Random();

    public AuthUseCase(UsuarioOutputPort usuarioOutputPort, PasswordEncoderOutputPort passwordEncoderOutputPort,
                       TokenOutputPort tokenOutputPort, CodigoRecuperacionOutputPort codigoRecuperacionOutputPort) {
        this.usuarioOutputPort = usuarioOutputPort;
        this.passwordEncoderOutputPort = passwordEncoderOutputPort;
        this.tokenOutputPort = tokenOutputPort;
        this.codigoRecuperacionOutputPort = codigoRecuperacionOutputPort;
    }

    public AuthUseCase(UsuarioOutputPort usuarioOutputPort, PasswordEncoderOutputPort passwordEncoderOutputPort,
                       TokenOutputPort tokenOutputPort) {
        this(usuarioOutputPort, passwordEncoderOutputPort, tokenOutputPort, null);
    }

    @Override
    public Usuario registrarUsuario(Usuario usuario) {
        if (usuarioOutputPort.existePorEmail(usuario.getEmail())) {
            throw new IllegalArgumentException("Error: El correo electrónico ya se encuentra registrado.");
        }
        validarContrasena(usuario.getPassword());
        usuario.setPassword(passwordEncoderOutputPort.encode(usuario.getPassword()));
        return usuarioOutputPort.guardar(usuario);
    }
    @Override
    public String login(String email, String password) {
        Usuario usuario = autenticarse(email, password);
        return tokenOutputPort.generarToken(usuario);
    }

    @Override
    public Map<String, Object> loginConDatos(String email, String password) {
        Usuario usuario = autenticarse(email, password);
        String token = tokenOutputPort.generarToken(usuario);

        Map<String, Object> respuesta = new HashMap<>();
        respuesta.put("token", token);
        respuesta.put("usuario", Map.of(
            "id", usuario.getId(),
                "nombre", usuario.getNombre(),
                "email", usuario.getEmail(),
                "rol", usuario.getRol() != null ? usuario.getRol().getNombrerol() : "USUARIO"
        ));
        return respuesta;
    }

    @Override
        public String generarCodigoRecuperacion(String email) {
        Usuario usuario = usuarioOutputPort.buscarPorEmail(email)
            .orElseThrow(() -> new IllegalArgumentException("Error: El correo ingresado no pertenece al personal de la farmacia."));
        String codigo = String.format("%06d", random.nextInt(1_000_000));
        codigoRecuperacionOutputPort.guardar(CodigoRecuperacion.builder()
            .usuario(usuario)
            .codigo(codigo)
            .fechaExpiracion(LocalDateTime.now().plusMinutes(10))
            .utilizado(false)
            .build());
        return codigo;
        }

        @Override
        public void restablecerContrasena(String email, String codigo, String nuevaContrasena) {
        Usuario usuario = usuarioOutputPort.buscarPorEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Error: El correo ingresado no pertenece al personal de la farmacia."));

        CodigoRecuperacion codigoRecuperacion = codigoRecuperacionOutputPort.buscarActivo(usuario, codigo)
            .filter(codigoGuardado -> codigoGuardado.getFechaExpiracion().isAfter(LocalDateTime.now()))
            .orElseThrow(() -> new IllegalArgumentException("El código de recuperación es inválido o ha expirado."));

        validarContrasena(nuevaContrasena);
        // Sella de forma segura la nueva clave antes de guardarla en MySQL
        usuario.setPassword(passwordEncoderOutputPort.encode(nuevaContrasena));
        usuarioOutputPort.guardar(usuario);
        codigoRecuperacion.setUtilizado(true);
        codigoRecuperacionOutputPort.guardar(codigoRecuperacion);
    }

    private void validarContrasena(String contrasena) {
        if (contrasena == null || !PASSWORD_PATTERN.matcher(contrasena).matches()) {
            throw new IllegalArgumentException(
                    "La contraseña debe tener entre 7 y 12 caracteres, incluir una mayúscula, una minúscula, un número y un carácter especial, sin espacios."
            );
        }
    }

    private Usuario autenticarse(String email, String password) {
        Usuario usuario = usuarioOutputPort.buscarPorEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Credenciales inválidas: Usuario no encontrado."));
        if (!passwordEncoderOutputPort.matches(password, usuario.getPassword())) {
            throw new IllegalArgumentException("Credenciales inválidas: Contraseña incorrecta.");
        }
        return usuario;
    }

}
