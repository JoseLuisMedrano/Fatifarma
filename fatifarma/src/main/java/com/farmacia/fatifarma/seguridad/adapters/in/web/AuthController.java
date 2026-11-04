package com.farmacia.fatifarma.seguridad.adapters.in.web;

import com.farmacia.fatifarma.seguridad.adapters.out.security.JwtAuthenticationFilter;
import com.farmacia.fatifarma.seguridad.domain.model.ResultadoLogin;
import com.farmacia.fatifarma.seguridad.domain.model.SesionActual;
import com.farmacia.fatifarma.seguridad.domain.model.Usuario;
import com.farmacia.fatifarma.seguridad.domain.service.CuentaBloqueadaException;
import com.farmacia.fatifarma.seguridad.ports.in.SeguridadInputPort;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping({"/api/v1/auth", "/api/auth"})
// La politica CORS vive unicamente en SecurityConfig.corsConfigurationSource() (allowlist por propiedad)
public class AuthController {
    private final SeguridadInputPort seguridadInputPort;
    private final SessionCookieManager sessionCookieManager;

    // Inyección por constructor del puerto de entrada (conecta con el AuthUseCase)
    public AuthController(SeguridadInputPort seguridadInputPort, SessionCookieManager sessionCookieManager) {
        this.seguridadInputPort = seguridadInputPort;
        this.sessionCookieManager = sessionCookieManager;
    }

    // EndPoint 1: Registro oficial de personal en la botica (HU01)
    @PostMapping({"/register", "/registrar"})
    public ResponseEntity<?> registrar(@RequestBody RegistroRequest solicitud) {
        try {
            if (solicitud == null || !solicitud.confirmarCoincide()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("error", "Las contraseñas ingresadas no coinciden."));
            }
            Usuario nuevoUsuario = seguridadInputPort.registrarUsuario(solicitud.aUsuario());
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                    "mensaje", "Usuario registrado con éxito.",
                    "usuario", UsuarioRespuesta.desde(nuevoUsuario)
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", e.getMessage()));
        }
    }

    // EndPoint 2: Inicio de Sesión. El JWT se entrega en cookie HttpOnly, nunca en el cuerpo
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> credenciales) {
        try {
            ResultadoLogin resultado = seguridadInputPort.login(
                    credenciales.get("email"),
                    credenciales.get("password")
            );

            return ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE,
                            sessionCookieManager.crear(resultado.getEmitido().getToken()).toString())
                    .body(resultado.getDatos());
        } catch (CuentaBloqueadaException e) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .header("Retry-After", String.valueOf(e.getSegundosRestantes()))
                    .body(Map.of("error", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", e.getMessage()));
        }
    }

    // EndPoint 3: Cierre de sesion con revocacion real del token
    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletRequest request) {
        SesionActual sesion = (SesionActual) request.getAttribute(JwtAuthenticationFilter.ATRIBUTO_TOKEN);
        if (sesion != null) {
            seguridadInputPort.cerrarSesion(sesion.getJti(), sesion.getEmailUsuario(), sesion.getExpiraEnEpochMillis());
        }
        return ResponseEntity.ok()
                .headers(sessionCookieManager.cabeceraEliminacion())
                .body(Map.of("mensaje", "Sesión cerrada."));
    }

    @PostMapping({"/recuperar", "/solicitar-codigo"})
    public ResponseEntity<?> solicitarRecuperacion(@RequestBody Map<String, String> payload) {
        String email = payload == null ? null : payload.get("email");
        if (email == null || email.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "El correo es obligatorio."));
        }

        try {
            String codigo = seguridadInputPort.generarCodigoRecuperacion(email);
            // Respuesta siempre igual: un correo no registrado tambien devuelve codigo, sin
            // persistirlo, para que no se pueda averiguar que correos existen.
            return ResponseEntity.ok(Map.of(
                "mensaje", "Si el correo está registrado, se generó un código de recuperación.",
                "codigo_auditoria", codigo
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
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
        } catch (CuentaBloqueadaException e) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .header("Retry-After", String.valueOf(e.getSegundosRestantes()))
                    .body(Map.of("error", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
        }
    }
}
