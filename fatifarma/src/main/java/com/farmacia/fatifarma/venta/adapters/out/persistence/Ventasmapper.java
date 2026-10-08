package com.farmacia.fatifarma.venta.adapters.out.persistence;

import com.farmacia.fatifarma.inventario.domain.model.Sucursal;
import com.farmacia.fatifarma.seguridad.domain.model.Usuario;
import com.farmacia.fatifarma.venta.domain.model.*;

import java.util.ArrayList;
import java.util.stream.Collectors;

public class Ventasmapper {

    // =========================================================================
    // 1. DE DOMINIO A ENTIDAD JPA (Para Guardar en la Base de Datos)
    // =========================================================================
    public static VentaEntity toEntity(Venta domain) {
        if (domain == null) return null;

        // Mapear Cliente
        ClienteEntity clienteEntity = null;
        if (domain.getCliente() != null) {
            clienteEntity = ClienteEntity.builder()
                    .id(domain.getCliente().getId())
                    .tipoDocumento(domain.getCliente().getTipoDocumento())
                    .numeroDocumento(domain.getCliente().getNumeroDocumento())
                    .nombreCompleto(domain.getCliente().getNombreCompleto())
                    .build();
        }

        // Mapear Receta. El medico se resuelve en el adaptador y se asigna despues:
        // los datos del medico pertenecen a la tabla medicos, no a la receta.
        RecetaEntity recetaEntity = null;
        if (domain.getReceta() != null) {
            recetaEntity = RecetaEntity.builder()
                    .id(domain.getReceta().getId())
                    .cliente(clienteEntity)
                    .recetaNumero(domain.getReceta().getRecetaNumero())
                    .fechaEmision(domain.getReceta().getFechaEmision())
                    .fechaVigencia(domain.getReceta().getFechaVigencia())
                    .recetaFotocopiadaBase64(domain.getReceta().getRecetaFotocopiadaBase64())
                    .fechaRegistroSistema(domain.getReceta().getFechaRegistroSistema())
                    .build();
        }

        // Mapear Comprobante (Boleta / Factura). El detalle de factura o boleta se adjunta despues:
        // el RUC y la razon social no pertenecen al comprobante, viven en la tabla facturas.
        ComprobanteEntity comprobanteEntity = null;
        if (domain.getComprobante() != null) {
            comprobanteEntity = ComprobanteEntity.builder()
                    .id(domain.getComprobante().getId())
                    .tipoComprobante(domain.getComprobante().getTipoComprobante())
                    .serieNumero(domain.getComprobante().getSerieNumero())
                    .fechaEmision(domain.getComprobante().getFechaEmision())
                    .build();
        }

        // Construir la Cabecera de la Venta
        VentaEntity entity = VentaEntity.builder()
                .id(domain.getId())
                .usuarioId(domain.getUsuario() != null ? domain.getUsuario().getId() : null)
                .sucursalId(domain.getSucursal() != null ? domain.getSucursal().getId() : null)
                .cliente(clienteEntity)
                .receta(recetaEntity)
                .comprobante(comprobanteEntity)
                .tipoVenta(domain.getTipoVenta())
                .fechaVenta(domain.getFechaVenta())
                .total(domain.getTotal())
                .metodoPago(domain.getMetodoPago())
                .build();

        // Mapear la lista de Detalles del carrito. La cabecera de cada linea la fija el adaptador
        // en cuanto la venta ya tiene id
        if (domain.getDetalles() != null) {
            entity.setDetalles(domain.getDetalles().stream()
                    .map(d -> DetalleVentaEntity.builder()
                            .id(d.getId())
                            .loteId(d.getLoteId())
                            .productoNombre(d.getProductoNombre())
                            .cantidad(d.getCantidad())
                            .precioUnitario(d.getPrecioUnitario())
                            .presentacionVenta(d.getPresentacionVenta())
                            .unidadesPorPresentacion(d.getUnidadesPorPresentacion())
                            .build())
                    .collect(Collectors.toList()));
        } else {
            entity.setDetalles(new ArrayList<>());
        }

        return entity;
    }

    // =========================================================================
    // 2. DE ENTIDAD JPA A DOMINIO PURO (Para retornar datos al Caso de Uso)
    // =========================================================================
    public static Venta toDomain(VentaEntity entity) {
        if (entity == null) return null;

        Cliente clienteDomain = null;
        if (entity.getCliente() != null) {
            clienteDomain = Cliente.builder()
                    .id(entity.getCliente().getId())
                    .tipoDocumento(entity.getCliente().getTipoDocumento())
                    .numeroDocumento(entity.getCliente().getNumeroDocumento())
                    .nombreCompleto(entity.getCliente().getNombreCompleto())
                    .build();
        }

        Receta recetaDomain = null;
        if (entity.getReceta() != null) {
            MedicoEntity medico = entity.getReceta().getMedico();
            recetaDomain = Receta.builder()
                    .id(entity.getReceta().getId())
                    .cliente(clienteDomain)
                    .recetaNumero(entity.getReceta().getRecetaNumero())
                    .medicoNombre(medico != null ? medico.getNombre() : null)
                    .tipoColegiatura(medico != null ? medico.getTipoColegiatura() : null)
                    .medicoColegiatura(medico != null ? medico.getColegiatura() : null)
                    .medicoRne(medico != null ? medico.getRne() : null)
                    .fechaEmision(entity.getReceta().getFechaEmision())
                    .fechaVigencia(entity.getReceta().getFechaVigencia())
                    .recetaFotocopiadaBase64(entity.getReceta().getRecetaFotocopiadaBase64())
                    .fechaRegistroSistema(entity.getReceta().getFechaRegistroSistema())
                    .build();
        }

        Comprobante comprobanteDomain = null;
        if (entity.getComprobante() != null) {
            // RUC y razon social solo existen en facturas: una boleta no lleva emisor
            FacturaEntity factura = entity.getComprobante().getFactura();
            comprobanteDomain = Comprobante.builder()
                    .id(entity.getComprobante().getId())
                    .tipoComprobante(entity.getComprobante().getTipoComprobante())
                    .serieNumero(entity.getComprobante().getSerieNumero())
                    .rucFactura(factura != null ? factura.getRuc() : null)
                    .razonSocialFactura(factura != null ? factura.getRazonSocial() : null)
                    .fechaEmision(entity.getComprobante().getFechaEmision())
                    .build();
        }

        // CORRECCIÓN DIRECTA: Instanciación sin usar builder cruzado para módulos externos
        Usuario usuarioDomain = null;
        if (entity.getUsuarioId() != null) {
            usuarioDomain = new Usuario();
            usuarioDomain.setId(entity.getUsuarioId());
        }

        Sucursal sucursalDomain = null;
        if (entity.getSucursalId() != null) {
            sucursalDomain = new Sucursal();
            sucursalDomain.setId(entity.getSucursalId());
        }

        Venta domain = Venta.builder()
                .id(entity.getId())
                .usuario(usuarioDomain)
                .sucursal(sucursalDomain)
                .cliente(clienteDomain)
                .receta(recetaDomain)
                .comprobante(comprobanteDomain)
                .tipoVenta(entity.getTipoVenta())
                .fechaVenta(entity.getFechaVenta())
                .Total(entity.getTotal())
                .metodoPago(entity.getMetodoPago())
                .build();

        if (entity.getDetalles() != null) {
            domain.setDetalles(entity.getDetalles().stream()
                    .map(e -> DetalleVenta.builder()
                            .id(e.getId())
                            .loteId(e.getLoteId())
                            .productoNombre(e.getProductoNombre())
                            .cantidad(e.getCantidad())
                            .precioUnitario(e.getPrecioUnitario())
                            .presentacionVenta(e.getPresentacionVenta())
                            .unidadesPorPresentacion(e.getUnidadesPorPresentacion())
                            .build())
                    .collect(Collectors.toList()));
        }

        return domain;
    }
}
