package com.farmacia.fatifarma.venta.domain.service;

import com.farmacia.fatifarma.venta.domain.model.Receta;
import com.farmacia.fatifarma.venta.domain.model.Venta;
import com.farmacia.fatifarma.venta.ports.in.VentasInputPort;
import com.farmacia.fatifarma.venta.ports.out.VentasOutputPort;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class VentasUseCase implements VentasInputPort {

    private final VentasOutputPort ventasOutputPort;

    // Inyección por constructor pura (sin anotaciones del framework para mantener el dominio aislado)
    public VentasUseCase(VentasOutputPort ventasOutputPort) {
        this.ventasOutputPort = ventasOutputPort;
    }

    @Override
    public Venta registrarVenta(Venta venta) {
        if (venta == null || venta.getUsuario() == null || venta.getUsuario().getId() == null
                || venta.getSucursal() == null || venta.getSucursal().getId() == null) {
            throw new IllegalArgumentException("La venta requiere un usuario y una sucursal válidos.");
        }
        if (venta.getCliente() == null || textoVacio(venta.getCliente().getTipoDocumento())
                || textoVacio(venta.getCliente().getNumeroDocumento()) || textoVacio(venta.getCliente().getNombreCompleto())) {
            throw new IllegalArgumentException("Completa el tipo y número de documento y el nombre del cliente.");
        }
        if (venta.getComprobante() == null || textoVacio(venta.getComprobante().getTipoComprobante())
                || textoVacio(venta.getComprobante().getSerieNumero())) {
            throw new IllegalArgumentException("La venta requiere un comprobante y una serie válidos.");
        }
        if (!"BOLETA".equalsIgnoreCase(venta.getComprobante().getTipoComprobante())
                && !"FACTURA".equalsIgnoreCase(venta.getComprobante().getTipoComprobante())) {
            throw new IllegalArgumentException("El comprobante debe ser boleta o factura.");
        }
        if (!"SIN_RECETA".equalsIgnoreCase(venta.getTipoVenta())
                && !"CON_RECETA".equalsIgnoreCase(venta.getTipoVenta())) {
            throw new IllegalArgumentException("Selecciona venta libre o venta con receta.");
        }
        if (!List.of("EFECTIVO", "YAPE", "TARJETA", "TRANSFERENCIA").contains(venta.getMetodoPago().toUpperCase())) {
            throw new IllegalArgumentException("Selecciona un método de pago válido.");
        }
        if ("FACTURA".equalsIgnoreCase(venta.getComprobante().getTipoComprobante())
                && (venta.getComprobante().getRucFactura() == null || !venta.getComprobante().getRucFactura().matches("[0-9]{11}")
                || textoVacio(venta.getComprobante().getRazonSocialFactura()))) {
            throw new IllegalArgumentException("La factura requiere RUC de 11 dígitos y razón social.");
        }
        if (textoVacio(venta.getMetodoPago()) || textoVacio(venta.getTipoVenta())) {
            throw new IllegalArgumentException("Selecciona el tipo de venta y el método de pago.");
        }

        // 1. Establecer marca de tiempo de la transacción
        venta.setFechaVenta(LocalDateTime.now());

        // 2. Control Regulatorio de Medicamentos (HU15)
        if ("CON_RECETA".equalsIgnoreCase(venta.getTipoVenta())) {
            if (venta.getReceta() == null) {
                throw new IllegalArgumentException("Error: Este tipo de venta exige una receta médica validada.");
            }

            Receta receta = venta.getReceta();
            receta.setFechaRegistroSistema(LocalDateTime.now()); // Sella el registro forense en el sistema
            if (textoVacio(receta.getRecetaNumero()) || textoVacio(receta.getMedicoNombre())
                    || textoVacio(receta.getTipoColegiatura()) || textoVacio(receta.getMedicoColegiatura())
                    || receta.getFechaEmision() == null) {
                throw new IllegalArgumentException("La receta requiere número, médico, colegiatura y fecha de emisión.");
            }
            if (!"CMP".equalsIgnoreCase(receta.getTipoColegiatura()) && !"COP".equalsIgnoreCase(receta.getTipoColegiatura())) {
                throw new IllegalArgumentException("La colegiatura médica debe ser CMP o COP.");
            }

            // Flexibilidad 3NF: Si el odontólogo (COP) o médico (CMP) no define vigencia, se omite el control de caducidad
            if (receta.getFechaVigencia() != null && receta.getFechaVigencia().isBefore(LocalDate.now())) {
                throw new IllegalStateException("Error: La receta médica presentada ya se encuentra expirada.");
            }
        } else {
            venta.setReceta(null); // Evita inyectar basura si es una venta regular libre
        }

        // 3. Control Contable e Inmutabilidad de precios
        if (venta.getDetalles() == null || venta.getDetalles().isEmpty()) {
            throw new IllegalArgumentException("No se puede procesar una venta sin productos en el carrito.");
        }

        venta.getDetalles().forEach(detalle -> {
            if (detalle.getLoteId() == null || textoVacio(detalle.getProductoNombre())
                    || detalle.getCantidad() == null || detalle.getCantidad() <= 0
                    || detalle.getPrecioUnitario() == null || !Double.isFinite(detalle.getPrecioUnitario()) || detalle.getPrecioUnitario() < 0
                    || textoVacio(detalle.getPresentacionVenta())
                    || detalle.getUnidadesPorPresentacion() == null || detalle.getUnidadesPorPresentacion() <= 0) {
                throw new IllegalArgumentException("Cada producto requiere lote, presentación, cantidad y precio válidos.");
            }
        });

        double sumaTotal = venta.getDetalles().stream()
                .mapToDouble(d -> d.getCantidad() * d.getPrecioUnitario())
                .sum();

        venta.setTotal(sumaTotal);

        // 4. Sellar la fecha del comprobante emitido (Boleta o Factura)
        if (venta.getComprobante() != null) {
            venta.getComprobante().setFechaEmision(venta.getFechaVenta());
        }

        // 5. Delegar el almacenamiento persistente al puerto de salida
        return ventasOutputPort.guardar(venta);
    }

    private boolean textoVacio(String valor) {
        return valor == null || valor.isBlank();
    }

    @Override
    public Venta buscarVentaPorId(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("El ID de búsqueda no puede ser nulo.");
        }
        return ventasOutputPort.buscarPorId(id);
    }

    @Override
    public List<Venta> listarHistorialVentas() {
        return ventasOutputPort.obtenerTodas();
    }
}
