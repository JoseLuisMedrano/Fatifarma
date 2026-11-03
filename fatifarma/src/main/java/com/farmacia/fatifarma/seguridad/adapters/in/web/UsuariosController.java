package com.farmacia.fatifarma.seguridad.adapters.in.web;

import com.farmacia.fatifarma.seguridad.adapters.out.security.JwtAuthenticationFilter;
import com.farmacia.fatifarma.seguridad.domain.model.AccesoDenegadoException;
import com.farmacia.fatifarma.seguridad.domain.model.Actor;
import com.farmacia.fatifarma.seguridad.domain.model.Usuario;
import com.farmacia.fatifarma.seguridad.ports.in.SeguridadInputPort;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/v1/usuarios")
public class UsuariosController {
    private final SeguridadInputPort seguridadInputPort;

    public UsuariosController(SeguridadInputPort seguridadInputPort) {
        this.seguridadInputPort = seguridadInputPort;
    }

    @GetMapping
    public ResponseEntity<?> listar(
            @RequestAttribute(JwtAuthenticationFilter.ATRIBUTO_ACTOR) Actor actor) {
        try {
            return ResponseEntity.ok(seguridadInputPort.listarUsuarios(actor).stream()
                    .map(UsuarioRespuesta::desde)
                    .toList());
        } catch (AccesoDenegadoException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{usuarioId}/rol")
    public ResponseEntity<?> cambiarRol(
            @RequestAttribute(JwtAuthenticationFilter.ATRIBUTO_ACTOR) Actor actor,
            @PathVariable Long usuarioId,
            @RequestBody CambioRolRequest solicitud) {
        try {
            Usuario actualizado = seguridadInputPort.cambiarRol(actor, usuarioId, solicitud.rol());
            return ResponseEntity.ok(Map.of(
                    "mensaje", "Rol actualizado. El usuario deberá iniciar sesión nuevamente.",
                    "usuario", UsuarioRespuesta.desde(actualizado)));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (NoSuchElementException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
        } catch (AccesoDenegadoException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        }
    }
}
