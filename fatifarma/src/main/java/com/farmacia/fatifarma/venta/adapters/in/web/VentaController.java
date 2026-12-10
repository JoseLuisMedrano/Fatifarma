package com.farmacia.fatifarma.venta.adapters.in.web;

import com.farmacia.fatifarma.auditoria.application.AuditoriaContexto;
import com.farmacia.fatifarma.seguridad.domain.model.AccesoDenegadoException;
import com.farmacia.fatifarma.seguridad.domain.model.Actor;
import com.farmacia.fatifarma.venta.domain.model.EtapaVenta;
import com.farmacia.fatifarma.venta.domain.model.Venta;
import com.farmacia.fatifarma.venta.ports.in.VentasInputPort;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Base64;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/ventas")
public class VentaController {
    private static final Logger LOG = LoggerFactory.getLogger(VentaController.class);
    private static final String ERROR_INTERNO = "Ocurrió un error inesperado al procesar la venta.";
    private final VentasInputPort ventasInputPort;

    @Autowired
    private ObjectMapper objectMapper;

    public VentaController(VentasInputPort ventasInputPort) {
        this.ventasInputPort = ventasInputPort;
    }

    @PostMapping(consumes = {"multipart/form-data"})
    public ResponseEntity<?> registrarVenta(@RequestPart("venta") String ventaJson,
                                             @RequestPart(value = "recetaArchivo", required = false) MultipartFile recetaArchivo,
                                             Actor actor,
                                             HttpServletRequest request) {
        try {
            Venta venta = objectMapper.readValue(ventaJson, Venta.class);
            AuditoriaContexto.registrarEtapa(
                    request, EtapaVenta.SOLICITUD_RECIBIDA, "COMPLETADA");
            if (venta.getComprobante() != null) {
                String tipo = venta.getComprobante().getTipoComprobante();
                if ("BOLETA".equalsIgnoreCase(tipo) || "FACTURA".equalsIgnoreCase(tipo)) {
                    AuditoriaContexto.tipoComprobante(request, tipo.toUpperCase());
                }
            }
            if (recetaArchivo != null && !recetaArchivo.isEmpty()) {
                // Aquí podrías guardar el archivo y asociarlo a la venta/receta
                // Por ahora solo validamos que existe
                LOG.info("Receta adjunta recibida: {}", recetaArchivo.getOriginalFilename());
            }
            Venta nuevaVenta = ventasInputPort.registrarVenta(
                    venta,
                    actor,
                    etapa -> AuditoriaContexto.registrarEtapa(request, etapa, "COMPLETADA"));
            AuditoriaContexto.referenciaId(request, nuevaVenta.getId());
            AuditoriaContexto.registrarEtapa(
                    request, EtapaVenta.EMISION_COMPLETADA, "COMPLETADA");
            return ResponseEntity.status(HttpStatus.CREATED).body(nuevaVenta);
        } catch (AccesoDenegadoException e) {
            registrarRechazo(request);
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        } catch (IllegalArgumentException e) {
            registrarRechazo(request);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        } catch (IllegalStateException e) {
            registrarRechazo(request);
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(e.getMessage());
        } catch (Exception e) {
            registrarRechazo(request);
            LOG.error("Error inesperado al registrar una venta", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ERROR_INTERNO);
        }
    }

    private void registrarRechazo(HttpServletRequest request) {
        AuditoriaContexto.registrarEtapa(request, EtapaVenta.EMISION_RECHAZADA, "ERROR");
    }

    // EndPoint 2: Buscar una venta específica por ID
    // Si la venta es de otro usuario se responde 404, igual que si no existe.
    @GetMapping("/{id}")
    public ResponseEntity<Venta> buscarPorId(@PathVariable Long id, Actor actor) {
        try {
            Venta venta = ventasInputPort.buscarVentaPorId(id, actor);
            if (venta != null) {
                return ResponseEntity.ok(venta);
            }
            return ResponseEntity.notFound().build();
        } catch (AccesoDenegadoException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
    }

    // EndPoint 3: Listar historial total de ventas realizadas (Para el módulo de Reportes HU11)
    // El propietario ve todas; los demás roles, solo las ventas que registraron.
    @GetMapping
    public ResponseEntity<List<Venta>> listarHistorial(Actor actor) {
        try {
            return ResponseEntity.ok(ventasInputPort.listarHistorialVentas(actor));
        } catch (AccesoDenegadoException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
    }

    // EndPoint 4: Adjuntar la copia de la receta a una venta con receta.
    // Solo el propietario o quien registro la venta; el archivo se guarda como
    // base64 en receta_fotocopiada_base64 sin tocar el resto de la venta.
    @PutMapping(value = "/{id}/receta/copia", consumes = {"multipart/form-data"})
    public ResponseEntity<?> adjuntarCopiaReceta(@PathVariable Long id,
                                                       @RequestPart("archivo") MultipartFile archivo,
                                                       Actor actor) {
        try {
            if (archivo == null || archivo.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of("error", "Selecciona el archivo de la copia de receta."));
            }
            String base64 = Base64.getEncoder().encodeToString(archivo.getBytes());
            Venta venta = ventasInputPort.adjuntarCopiaReceta(id, base64, actor);
            if (venta == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(venta);
        } catch (AccesoDenegadoException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            LOG.error("Error inesperado al adjuntar la copia de receta", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ERROR_INTERNO);
        }
    }
}