package com.farmacia.seguridad.adapters.in.web;

import com.farmacia.seguridad.domain.model.Usuario;
import com.farmacia.seguridad.ports.in.SeguridadInputPort;
import com.farmacia.seguridad.ports.out.UsuarioOutputPort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final SeguridadInputPort seguridadInputPort;
    private final UsuarioOutputPort usuarioOutputPort;

    public AuthController(
            SeguridadInputPort seguridadInputPort,
            UsuarioOutputPort usuarioOutputPort) {
        this.seguridadInputPort = seguridadInputPort;
        this.usuarioOutputPort = usuarioOutputPort;
    }

    @PostMapping("/registrar")
    public ResponseEntity<?> registrar(@RequestBody Usuario usuario) {
        try {
            if (usuario.getEmail() == null || usuario.getEmail().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(
                        Map.of("error", "Debe ingresar obligatoriamente un correo electrónico.")
                );
            }

            if (usuario.getPassword() == null || usuario.getPassword().trim().isEmpty()) {
                return ResponseEntity.badRequest().body(
                        Map.of("error", "La contraseña no puede estar vacía.")
                );
            }

            if (usuario.getRol() == null || usuario.getRol().getId() == null) {
                return ResponseEntity.badRequest().body(
                        Map.of("error", "Debe seleccionar obligatoriamente un rol relacional para el usuario.")
                );
            }

            Usuario guardado = seguridadInputPort.registrarUsuario(usuario);

            return ResponseEntity.ok(Map.of(
                    "mensaje", "Usuario registrado con éxito en SIGIFARM",
                    "id", guardado.getId(),
                    "nombre", guardado.getNombre(),
                    "email", guardado.getEmail(),
                    "rol", guardado.getRol() != null
                            ? guardado.getRol().getNombreRol()
                            : "ASIGNADO"
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", mensajeError(e))
            );
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> request) {
        try {
            String email = request.get("email");
            String password = request.get("password");

            if (email == null || password == null) {
                return ResponseEntity.badRequest().body(
                        Map.of("error", "Email y contraseña son requeridos.")
                );
            }

            String token = seguridadInputPort.autenticarUsuario(email, password);

            Usuario usuarioLogueado = usuarioOutputPort.buscarPorEmail(email.trim())
                    .orElseThrow(() ->
                            new RuntimeException("El usuario no pudo ser recuperado.")
                    );

            String nombreRol = usuarioLogueado.getRol() != null
                    ? usuarioLogueado.getRol().getNombreRol()
                    : "EMPLEADO";

            return ResponseEntity.ok(Map.of(
                    "token", token,
                    "nombre", usuarioLogueado.getNombre(),
                    "rol", nombreRol
            ));
        } catch (Exception e) {
            return ResponseEntity.status(401).body(
                    Map.of("error", mensajeError(e))
            );
        }
    }

    @PostMapping("/recuperar")
    public ResponseEntity<?> recuperarContrasena(
            @RequestBody Map<String, String> request) {
        try {
            String email = request.get("email");

            if (email == null || email.trim().isEmpty()) {
                return ResponseEntity.badRequest().body(
                        Map.of("error", "Debe ingresar un correo electrónico válido.")
                );
            }

            Map<String, Object> resultado =
                    seguridadInputPort.solicitarRecuperacionClave(email.trim());

            return ResponseEntity.ok(resultado);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", mensajeError(e))
            );
        }
    }

    @PostMapping("/restablecer-clave")
    public ResponseEntity<?> restablecerClave(
            @RequestBody Map<String, String> request) {
        try {
            String email = request.get("email");
            String codigoVerificacion = request.get("codigoVerificacion");
            String nuevaPassword = request.get("nuevaPassword");

            if (email == null || email.trim().isEmpty()
                    || codigoVerificacion == null || codigoVerificacion.trim().isEmpty()
                    || nuevaPassword == null || nuevaPassword.trim().isEmpty()) {
                return ResponseEntity.badRequest().body(
                        Map.of(
                                "error",
                                "Email, código de verificación y nueva contraseña son requeridos."
                        )
                );
            }

            Map<String, Object> resultado = seguridadInputPort.restablecerClave(
                    email.trim(),
                    codigoVerificacion.trim(),
                    nuevaPassword
            );

            return ResponseEntity.ok(resultado);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", mensajeError(e))
            );
        }
    }

    private String mensajeError(Exception e) {
        return e.getMessage() != null
                ? e.getMessage()
                : "Ocurrió un error procesando la solicitud.";
    }
}