package com.farmacia.fatifarma.inventario.adapters.in.web;

import com.farmacia.fatifarma.inventario.domain.model.Lote;
import com.farmacia.fatifarma.inventario.domain.model.Producto;
import com.farmacia.fatifarma.inventario.domain.model.Proveedor;
import com.farmacia.fatifarma.inventario.domain.model.Categoria;
import com.farmacia.fatifarma.inventario.domain.model.Sucursal;
import com.farmacia.fatifarma.inventario.ports.in.InventarioInputPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/inventario")
@CrossOrigin(origins = {
    "http://localhost:5173",
    "http://127.0.0.1:5173",
    "http://localhost:4200"
})
public class InventarioController {

    private final InventarioInputPort inventarioInputPort;

    public InventarioController(InventarioInputPort inventarioInputPort) {
        this.inventarioInputPort = inventarioInputPort;
    }

    // EndPoint 1: Consultar el catálogo maestro de la botica (Ruta declarada en SecurityConfig)
    @GetMapping("/consultar")
    public ResponseEntity<List<Producto>> obtenerCatalogo() {
        return ResponseEntity.ok(inventarioInputPort.consultarCatalogo());
    }

    @GetMapping("/categorias")
    public ResponseEntity<List<Categoria>> obtenerCategorias() {
        return ResponseEntity.ok(inventarioInputPort.listarCategorias());
    }

    @PostMapping("/categorias")
    public ResponseEntity<?> registrarCategoria(@RequestBody Categoria categoria) {
        try {
            return ResponseEntity.status(HttpStatus.CREATED).body(inventarioInputPort.registrarCategoria(categoria));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/sucursales")
    public ResponseEntity<List<Sucursal>> obtenerSucursales() {
        return ResponseEntity.ok(inventarioInputPort.listarSucursales());
    }

    @GetMapping("/proveedores")
    public ResponseEntity<List<Proveedor>> obtenerProveedores() {
        return ResponseEntity.ok(inventarioInputPort.listarProveedores());
    }

    @PostMapping("/lotes")
    public ResponseEntity<?> registrarLote(@RequestBody Lote lote) {
        try {
            return ResponseEntity.status(HttpStatus.CREATED).body(inventarioInputPort.ingresarLote(lote));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // EndPoint 2: Registrar un nuevo medicamento/producto en el catálogo maestro
    @PostMapping("/modificar/producto")
    public ResponseEntity<?> registrarNuevoProducto(@RequestBody Producto producto) {
        try {
            Producto guardado = inventarioInputPort.registrarProducto(producto);
            return ResponseEntity.status(HttpStatus.CREATED).body(guardado);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PutMapping("/productos/{id}")
    public ResponseEntity<?> actualizarProducto(@PathVariable Long id, @RequestBody Producto producto) {
        producto.setId(id);
        try {
            return ResponseEntity.ok(inventarioInputPort.actualizarProducto(producto));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PutMapping("/lotes/{id}")
    public ResponseEntity<?> actualizarLote(@PathVariable Long id, @RequestBody Lote lote) {
        lote.setId(id);
        try {
            return ResponseEntity.ok(inventarioInputPort.actualizarLote(lote));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // EndPoint 3: Registrar un Proveedor antes de la compra de mercadería
    @PostMapping("/proveedores")
    public ResponseEntity<?> registrarProveedor(@RequestBody Proveedor proveedor) {
        try {
            Proveedor guardado = inventarioInputPort.registrarProveedor(proveedor);
            return ResponseEntity.status(HttpStatus.CREATED).body(guardado);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // EndPoint 4: Consultar existencias de lotes por sedes físicas de Ate (HU05)
    @GetMapping("/lotes/{sucursalId}")
    public ResponseEntity<List<Lote>> obtenerLotesSede(@PathVariable Long sucursalId) {
        return ResponseEntity.ok(inventarioInputPort.listarLotesPorSucursal(sucursalId));
    }
}
