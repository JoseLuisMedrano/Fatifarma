package com.farmacia.fatifarma.venta.adapters.out.persistence;

import com.farmacia.fatifarma.inventario.domain.model.Sucursal;
import com.farmacia.fatifarma.seguridad.domain.model.Usuario;
import com.farmacia.fatifarma.venta.domain.model.*;

import java.util.ArrayList;
import java.util.List;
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

        // Mapear Receta
        RecetaEntity recetaEntity = null;
        if (domain.getReceta() != null) {
            recetaEntity = RecetaEntity.builder()
                    .id(domain.getReceta().getId())
                    .cliente(clienteEntity)
                    .recetaNumero(domain.getReceta().getRecetaNumero())
                    .medicoNombre(domain.getReceta().getMedicoNombre())
                    .tipoColegiatura(domain.getReceta().getTipoColegiatura())
                    .medicoColegiatura(domain.getReceta().getMedicoColegiatura())
                    .medicoRne(domain.getReceta().getMedicoRne())
                    .fechaEmision(domain.getReceta().getFechaEmision())
                    .fechaVigencia(domain.getReceta().getFechaVigencia())
                    .recetaFotocopiadaBase64(domain.getReceta().getRecetaFotocopiadaBase64())
                    .fechaRegistroSistema(domain.getReceta().getFechaRegistroSistema())
                    .build();
        }

        // Mapear Comprobante (Boleta / Factura)
        ComprobanteEntity comprobanteEntity = null;
        if (domain.getComprobante() != null) {
            comprobanteEntity = ComprobanteEntity.builder()
                    .id(domain.getComprobante().getId())
                    .tipoComprobante(domain.getComprobante().getTipoComprobante())
                    .serieNumero(domain.getComprobante().getSerieNumero())
                    .rucFactura(domain.getComprobante().getRucFactura())
                    .razonSocialFactura(domain.getComprobante().getRazonSocialFactura())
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

        // Mapear la lista de Detalles del carrito
        if (domain.getDetalles() != null) {

    List<DetalleVentaEntity> detallesEntity = domain.getDetalles().stream()
            .map(d -> DetalleVentaEntity.builder()
                    .id(d.getId())
                    .loteId(d.getLoteId())
                    .productoNombre(d.getProductoNombre())
                    .cantidad(d.getCantidad())
                    .precioUnitario(d.getPrecioUnitario())
                    .presentacionVenta(d.getPresentacionVenta())
                    .unidadesPorPresentacion(d.getUnidadesPorPresentacion())
                    .venta(entity)
                    .build())
            .collect(Collectors.toList());

    entity.setDetalles(detallesEntity);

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
            recetaDomain = Receta.builder()
                    .id(entity.getReceta().getId())
                    .cliente(clienteDomain)
                    .recetaNumero(entity.getReceta().getRecetaNumero())
                    .medicoNombre(entity.getReceta().getMedicoNombre())
                    .tipoColegiatura(entity.getReceta().getTipoColegiatura())
                    .medicoColegiatura(entity.getReceta().getMedicoColegiatura())
                    .medicoRne(entity.getReceta().getMedicoRne())
                    .fechaEmision(entity.getReceta().getFechaEmision())
                    .fechaVigencia(entity.getReceta().getFechaVigencia())
                    .recetaFotocopiadaBase64(entity.getReceta().getRecetaFotocopiadaBase64())
                    .fechaRegistroSistema(entity.getReceta().getFechaRegistroSistema())
                    .build();
        }

        Comprobante comprobanteDomain = null;
        if (entity.getComprobante() != null) {
            comprobanteDomain = Comprobante.builder()
                    .id(entity.getComprobante().getId())
                    .tipoComprobante(entity.getComprobante().getTipoComprobante())
                    .serieNumero(entity.getComprobante().getSerieNumero())
                    .rucFactura(entity.getComprobante().getRucFactura())
                    .razonSocialFactura(entity.getComprobante().getRazonSocialFactura())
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
