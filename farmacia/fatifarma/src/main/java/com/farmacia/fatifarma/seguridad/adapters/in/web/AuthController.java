package com.farmacia.fatifarma.seguridad.adapters.in.web;

import com.farmacia.fatifarma.seguridad.domain.model.Usuario;
import com.farmacia.fatifarma.seguridad.ports.in.SeguridadInputPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping({"/api/v1/auth", "/api/auth"})
@CrossOrigin(origins = "*")
public class AuthController {
    private final SeguridadInputPort seguridadInputPort;

    // Inyección por constructor del puerto de entrada (conecta con el AuthUseCase)
    public AuthController(SeguridadInputPort seguridadInputPort) {
        this.seguridadInputPort = seguridadInputPort;
    }

    // EndPoint 1: Registro oficial de personal en la botica (HU01)
    @PostMapping({"/register", "/registrar"})
    public ResponseEntity<?> registrar(@RequestBody Usuario usuario) {
        try {
            Usuario nuevoUsuario = seguridadInputPort.registrarUsuario(usuario);
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                    "mensaje", "Usuario registrado con éxito.",
                    "usuario", nuevoUsuario
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", e.getMessage()));
        }
    }

    // EndPoint 2: Inicio de Sesión y obtención del JWT real con roles (HU02)
    @PostMapping({"/login", "/login"})
    public ResponseEntity<?> login(@RequestBody Map<String, String> credenciales) {
        try {
            Map<String, Object> respuesta = seguridadInputPort.loginConDatos(
                    credenciales.get("email"),
                    credenciales.get("password")
            );
            return ResponseEntity.ok(respuesta);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping({"/recuperar", "/solicitar-codigo"})
    public ResponseEntity<?> solicitarRecuperacion(@RequestBody Map<String, String> payload) {
        String email = payload.get("email");
        if (email == null || email.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "El correo es obligatorio."));
        }

        try {
            String codigo = seguridadInputPort.generarCodigoRecuperacion(email);
            return ResponseEntity.ok(Map.of(
                "mensaje", "Código enviado correctamente.",
                "codigo_auditoria", codigo
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
        }
    }

    // EndPoint 3: Restablecer contraseña directamente por correo electrónico (HU03 Simplificada)
    @PostMapping({"/reset-password", "/restablecer-clave"})
    public ResponseEntity<?> restablecerContrasena(@RequestBody Map<String, String> payload) {
        try {
            String email = payload.get("email");
            String nuevaContrasena = payload.get("nuevaContrasena");
            if (nuevaContrasena == null || nuevaContrasena.isBlank()) {
                nuevaContrasena = payload.get("nuevaPassword");
            }

            String codigo = payload.get("codigoVerificacion");
            seguridadInputPort.restablecerContrasena(email, codigo, nuevaContrasena);
            return ResponseEntity.ok(Map.of("message", "Contraseña actualizada correctamente en el sistema."));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
        }
    }
}
