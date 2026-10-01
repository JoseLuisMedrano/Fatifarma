package com.farmacia.fatifarma.venta.adapters.out.persistence;

import com.farmacia.fatifarma.inventario.adapters.persistence.LoteEntity;
import com.farmacia.fatifarma.inventario.adapters.persistence.SpringDataLoteRepository;
import com.farmacia.fatifarma.venta.domain.model.DetalleVenta;
import com.farmacia.fatifarma.venta.domain.model.Venta;
import com.farmacia.fatifarma.venta.ports.out.VentasOutputPort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class MySQLVentasAdapter implements VentasOutputPort{
    private final SpringDataVentaRepository springDataVentaRepository;
    private final SpringDataClienteRepository clienteRepository;
    private final SpringDataLoteRepository loteRepository;

    // Inyección de dependencias por constructor obligatoria
    public MySQLVentasAdapter(SpringDataVentaRepository springDataVentaRepository,
                              SpringDataClienteRepository clienteRepository,
                              SpringDataLoteRepository loteRepository) {
        this.springDataVentaRepository = springDataVentaRepository;
        this.clienteRepository = clienteRepository;
        this.loteRepository = loteRepository;
    }

    @Override
    @Transactional
    public Venta guardar(Venta venta) {
        clienteRepository.findByNumeroDocumento(venta.getCliente().getNumeroDocumento())
                .ifPresent(clienteExistente -> venta.getCliente().setId(clienteExistente.getId()));

        for (DetalleVenta detalle : venta.getDetalles()) {
            LoteEntity lote = loteRepository.findById(detalle.getLoteId())
                    .orElseThrow(() -> new IllegalArgumentException("El lote seleccionado ya no existe."));
            int unidadesBase = Math.multiplyExact(detalle.getCantidad(), detalle.getUnidadesPorPresentacion());
            if (lote.getSucursal() == null || !lote.getSucursal().getId().equals(venta.getSucursal().getId())) {
                throw new IllegalArgumentException("El lote no pertenece a la sucursal seleccionada para la venta.");
            }
            if (lote.getFechaVencimiento() == null || lote.getFechaVencimiento().isBefore(LocalDate.now())) {
                throw new IllegalArgumentException("No se puede vender el lote " + lote.getCodigoLote() + " porque está vencido.");
            }
            if (lote.getCantidad() < unidadesBase) {
                throw new IllegalArgumentException("Stock insuficiente en el lote " + lote.getCodigoLote() + ". Disponible: " + lote.getCantidad() + " unidades.");
            }
            lote.setCantidad(lote.getCantidad() - unidadesBase);
            detalle.setProductoNombre(lote.getProducto().getNombre());
            loteRepository.save(lote);
        }

        // 1. Traducir el objeto Domain Puro a una Entity de JPA
        VentaEntity entityAGuardar = Ventasmapper.toEntity(venta);

        // 2. Guardar en MySQL usando la cascada completa (Venta + Detalles + Comprobante)
        VentaEntity entityGuardada = springDataVentaRepository.save(entityAGuardar);

        // 3. Traducir de vuelta el resultado a un objeto Domain Puro para el UseCase
        return Ventasmapper.toDomain(entityGuardada);
    }

    @Override
    public Venta buscarPorId(Long id) {
        return springDataVentaRepository.findById(id)
                .map(Ventasmapper::toDomain)
                .orElse(null);
    }

    @Override
    public List<Venta> obtenerTodas() {
        return springDataVentaRepository.findAll().stream()
                .map(Ventasmapper::toDomain)
                .collect(Collectors.toList());
    }
}

