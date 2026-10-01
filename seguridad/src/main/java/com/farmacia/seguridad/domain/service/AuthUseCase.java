package com.farmacia.seguridad.domain.service;

import com.farmacia.seguridad.domain.model.CodigoRecuperacion;
import com.farmacia.seguridad.domain.model.Rol;
import com.farmacia.seguridad.domain.model.Usuario;
import com.farmacia.seguridad.ports.in.SeguridadInputPort;
import com.farmacia.seguridad.ports.out.CodigoRecuperacionOutputPort;
import com.farmacia.seguridad.ports.out.NotificacionesClientPort;
import com.farmacia.seguridad.ports.out.PasswordEncoderOutputPort;
import com.farmacia.seguridad.ports.out.TokenOutputPort;
import com.farmacia.seguridad.ports.out.UsuarioOutputPort;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

public class AuthUseCase implements SeguridadInputPort {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(AuthUseCase.class);

    private static final String PASSWORD_REGEX =
            "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=!\\-_])(?=\\S+$).{7,12}$";
    private static final Pattern PASSWORD_PATTERN =
            Pattern.compile(PASSWORD_REGEX);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int MAX_INTENTOS_CODIGO = 5;

    private final UsuarioOutputPort usuarioOutputPort;
    private final TokenOutputPort tokenOutputPort;
    private final PasswordEncoderOutputPort passwordEncoderOutputPort;
    private final NotificacionesClientPort notificacionesClientPort;
    private final CodigoRecuperacionOutputPort codigoRecuperacionOutputPort;
    private final boolean exponerCodigoEnRespuesta;

    public AuthUseCase(
            UsuarioOutputPort usuarioOutputPort,
            TokenOutputPort tokenOutputPort,
            PasswordEncoderOutputPort passwordEncoderOutputPort,
            NotificacionesClientPort notificacionesClientPort,
            CodigoRecuperacionOutputPort codigoRecuperacionOutputPort,
            boolean exponerCodigoEnRespuesta) {
        this.usuarioOutputPort = usuarioOutputPort;
        this.tokenOutputPort = tokenOutputPort;
        this.passwordEncoderOutputPort = passwordEncoderOutputPort;
        this.notificacionesClientPort = notificacionesClientPort;
        this.codigoRecuperacionOutputPort = codigoRecuperacionOutputPort;
        this.exponerCodigoEnRespuesta = exponerCodigoEnRespuesta;
    }

    @Override
    public Usuario registrarUsuario(Usuario usuario) {
        if (usuario == null) {
            throw new IllegalArgumentException(
                    "Los datos del usuario son requeridos."
            );
        }

        if (usuario.getEmail() == null || usuario.getEmail().trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "El correo electrónico es requerido."
            );
        }

        if (usuario.getNombre() == null || usuario.getNombre().trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre es requerido.");
        }

        if (usuario.getRol() == null || usuario.getRol().getId() == null) {
            throw new IllegalArgumentException("Debe seleccionar un ID de rol.");
        }

        String email = normalizarEmail(usuario.getEmail());
        usuario.setEmail(email);

        Long idRolRecibido = usuario.getRol().getId();
        Optional<Usuario> porEmailOpt =
                usuarioOutputPort.buscarPorEmail(email);

        if (porEmailOpt.isPresent()) {
            Usuario existente = porEmailOpt.get();
            String rolExistenteNombre = existente.getRol() != null
                    ? existente.getRol().getNombreRol()
                    : "SIN_ROL";

            Map<String, Object> alerta = new HashMap<>();
            alerta.put("tipoAlerta", "FRAUDE_DUPLICIDAD_CORREO");
            alerta.put("nombreEmpleado", usuario.getNombre());
            alerta.put("emailIntento", email);
            alerta.put("rolSolicitadoId", idRolRecibido.toString());
            alerta.put("rolExistente", rolExistenteNombre);
            alerta.put("fechaHoraIntento", LocalDateTime.now().toString());
            alerta.put(
                    "mensajeDetalle",
                    "Se bloqueó un intento de registro con un correo ya registrado."
            );

            notificacionesClientPort.enviarAlertaFraude(alerta);

            throw new IllegalArgumentException(
                    "El correo electrónico ya está registrado con el perfil de '"
                            + rolExistenteNombre + "'."
            );
        }

        Optional<Usuario> porNombreOpt =
                usuarioOutputPort.buscarPorNombre(usuario.getNombre().trim());

        if (porNombreOpt.isPresent()) {
            Usuario existentePorNombre = porNombreOpt.get();

            Rol rolSolicitado = usuarioOutputPort
                    .buscarRolPorId(idRolRecibido)
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "El rol seleccionado no es válido."
                            )
                    );

            String rolOriginal = existentePorNombre.getRol() != null
                    ? existentePorNombre.getRol().getNombreRol()
                    : "SIN_ROL";
            String nombreRolSolicitado =
                    rolSolicitado.getNombreRol().trim();

            if (!rolOriginal.equalsIgnoreCase(nombreRolSolicitado)) {
                Map<String, Object> alerta = new HashMap<>();
                alerta.put("tipoAlerta", "FRAUDE_ESCALADO_ROLES");
                alerta.put("nombreEmpleado", usuario.getNombre());
                alerta.put("emailIntento", email);
                alerta.put(
                        "rolSolicitado",
                        nombreRolSolicitado.toUpperCase(Locale.ROOT)
                );
                alerta.put("rolOriginalAsignado", rolOriginal);
                alerta.put("fechaHoraIntento", LocalDateTime.now().toString());
                alerta.put(
                        "mensajeDetalle",
                        "Intento de re-registro con un correo alternativo y un rol distinto."
                );

                notificacionesClientPort.enviarAlertaFraude(alerta);

                throw new IllegalArgumentException(
                        "El empleado ya está registrado con el perfil de '"
                                + rolOriginal + "' y no puede registrarse con otro rol."
                );
            }
        }

        validarComplejidadPassword(usuario.getPassword());

        Rol rolExistente = usuarioOutputPort
                .buscarRolPorId(idRolRecibido)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "El rol seleccionado no es válido."
                        )
                );

        usuario.setPassword(
                passwordEncoderOutputPort.encriptar(usuario.getPassword())
        );
        usuario.setRol(rolExistente);

        return usuarioOutputPort.guardarUsuario(usuario);
    }

    @Override
    public String autenticarUsuario(String email, String password) {
        String emailNormalizado = normalizarEmail(email);

        Usuario usuario = usuarioOutputPort
                .buscarPorEmail(emailNormalizado)
                .orElseThrow(() ->
                        new IllegalArgumentException("Credenciales inválidas.")
                );

        if (password == null
                || !passwordEncoderOutputPort.verificar(
                password,
                usuario.getPassword())) {
            throw new IllegalArgumentException("Credenciales inválidas.");
        }

        return tokenOutputPort.generarToken(usuario);
    }

    @Override
    public Map<String, Object> solicitarRecuperacionClave(String email) {
        String emailNormalizado = normalizarEmail(email);

        Usuario usuario = usuarioOutputPort
                .buscarPorEmail(emailNormalizado)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "El correo ingresado no pertenece a ningún empleado de la botica."
                        )
                );

        String codigo = "FATIFARMA-" + String.format(
                Locale.ROOT,
                "%06d",
                SECURE_RANDOM.nextInt(1_000_000)
        );

        Long idExistente = codigoRecuperacionOutputPort
                .buscarPorEmail(emailNormalizado)
                .map(CodigoRecuperacion::getId)
                .orElse(null);

        CodigoRecuperacion codigoGuardado = CodigoRecuperacion.builder()
                .id(idExistente)
                .email(emailNormalizado)
                .codigoHash(passwordEncoderOutputPort.encriptar(codigo))
                .expiraEn(LocalDateTime.now().plusMinutes(10))
                .intentosFallidos(0)
                .build();

        codigoRecuperacionOutputPort.guardar(codigoGuardado);

        try {
            Map<String, Object> datosNotificacion = new HashMap<>();
            datosNotificacion.put("emailDestino", usuario.getEmail());
            datosNotificacion.put("nombreEmpleado", usuario.getNombre());
            datosNotificacion.put("codigoVerificacion", codigo);
            datosNotificacion.put(
                    "timestamp",
                    LocalDateTime.now().toString()
            );

            notificacionesClientPort.enviarAlertaRecuperacion(
                    datosNotificacion
            );
        } catch (RuntimeException envio) {
            try {
                codigoRecuperacionOutputPort.eliminarPorEmail(emailNormalizado);
            } catch (RuntimeException limpieza) {
                envio.addSuppressed(limpieza);
            }

            LOGGER.error(
                    "Falló el envío del correo de recuperación.",
                    envio
            );

            throw new IllegalStateException(
                    "No se pudo enviar el código de recuperación.",
                    envio
            );
        }

        Map<String, Object> respuesta = new HashMap<>();
        respuesta.put("mensaje", "Solicitud procesada. Revisa tu correo.");
        respuesta.put(
                "estado_proceso",
                "ENVIADO_A_NOTIFICACIONES_SERVICE"
        );

        if (exponerCodigoEnRespuesta) {
            respuesta.put("codigo_auditoria", codigo);
        }

        return respuesta;
    }

    @Override
    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public Map<String, Object> restablecerClave(
            String email,
            String codigoVerificacion,
            String nuevaPassword) {

        String emailNormalizado = normalizarEmail(email);

        if (codigoVerificacion == null
                || codigoVerificacion.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "El código de verificación es requerido."
            );
        }

        validarComplejidadPassword(nuevaPassword);

        CodigoRecuperacion codigo = codigoRecuperacionOutputPort
                .buscarPorEmailParaActualizacion(emailNormalizado)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "El código es inválido o ha vencido."
                        )
                );

        if (!codigo.getExpiraEn().isAfter(LocalDateTime.now())
                || codigo.getIntentosFallidos() >= MAX_INTENTOS_CODIGO) {
            codigoRecuperacionOutputPort.eliminarPorEmail(emailNormalizado);
            throw new IllegalArgumentException(
                    "El código es inválido o ha vencido."
            );
        }

        boolean codigoValido = passwordEncoderOutputPort.verificar(
                codigoVerificacion.trim(),
                codigo.getCodigoHash()
        );

        if (!codigoValido) {
            int intentos = codigo.getIntentosFallidos() + 1;

            if (intentos >= MAX_INTENTOS_CODIGO) {
                codigoRecuperacionOutputPort.eliminarPorEmail(emailNormalizado);
            } else {
                codigo.setIntentosFallidos(intentos);
                codigoRecuperacionOutputPort.guardar(codigo);
            }

            throw new IllegalArgumentException(
                    "El código de verificación no es válido."
            );
        }

        Usuario usuario = usuarioOutputPort
                .buscarPorEmail(emailNormalizado)
                .orElseThrow(() ->
                        new IllegalArgumentException("El usuario ya no existe.")
                );

        usuario.setPassword(
                passwordEncoderOutputPort.encriptar(nuevaPassword)
        );
        usuarioOutputPort.guardarUsuario(usuario);
        codigoRecuperacionOutputPort.eliminarPorEmail(emailNormalizado);

        return Map.of(
                "mensaje",
                "Contraseña restablecida correctamente."
        );
    }

    private void validarComplejidadPassword(String password) {
        if (password == null || password.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "La contraseña no puede estar vacía."
            );
        }

        if (!PASSWORD_PATTERN.matcher(password).matches()) {
            throw new IllegalArgumentException(
                    "La contraseña debe tener entre 7 y 12 caracteres, "
                            + "incluir mayúscula, minúscula, número "
                            + "y carácter especial."
            );
        }
    }

    private String normalizarEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "El correo electrónico es requerido."
            );
        }

        return email.trim().toLowerCase(Locale.ROOT);
    }
}