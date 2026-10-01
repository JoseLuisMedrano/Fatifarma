package com.farmacia.fatifarma.venta.adapters.in.web;

import com.farmacia.fatifarma.venta.domain.model.Venta;
import com.farmacia.fatifarma.venta.ports.in.VentasInputPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/ventas")
// Habilita la comunicación con tu servidor Frontend (ajusta el puerto si es necesario)
@CrossOrigin(origins = "")
public class VentaController {
    private final VentasInputPort ventasInputPort;

    // Inyección automática del Bean configurado previamente
    public VentaController(VentasInputPort ventasInputPort) {
        this.ventasInputPort = ventasInputPort;
    }

    // EndPoint 1: Registrar una Venta (HU09, HU10, HU15)
    // Procesa boletas, facturas, clientes y validación forense de recetas
    @PostMapping
    public ResponseEntity<?> registrarVenta(@RequestBody Venta venta) {
        try {
            Venta nuevaVenta = ventasInputPort.registrarVenta(venta);
            return ResponseEntity.status(HttpStatus.CREATED).body(nuevaVenta);
        } catch (IllegalArgumentException e) {
            // Control de errores de carrito vacío o falta de receta obligatoria
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        } catch (IllegalStateException e) {
            // Control de errores específicos de negocio (Ej: Receta médica vencida)
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error interno al procesar la venta en caja: " + e.getMessage());
        }
    }

    // EndPoint 2: Buscar una venta específica por ID
    @GetMapping("/{id}")
    public ResponseEntity<Venta> buscarPorId(@PathVariable Long id) {
        Venta venta = ventasInputPort.buscarVentaPorId(id);
        if (venta != null) {
            return ResponseEntity.ok(venta);
        }
        return ResponseEntity.notFound().build();
    }

    // EndPoint 3: Listar historial total de ventas realizadas (Para el módulo de Reportes HU11)
    @GetMapping
    public ResponseEntity<List<Venta>> listarHistorial() {
        List<Venta> historial = ventasInputPort.listarHistorialVentas();
        return ResponseEntity.ok(historial);
    }
}

