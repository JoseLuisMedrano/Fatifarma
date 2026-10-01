package com.farmacia.fatifarma.inventario.adapters.persistence;

import com.farmacia.fatifarma.inventario.domain.model.*;

public class InventarioMapper {

    // =========================================================================
    // 1. DE DOMINIO A ENTIDAD JPA (Para Guardar en la Base de Datos)
    // =========================================================================
    public static CategoriaEntity toEntity(Categoria domain) {
        if (domain == null) return null;
        return CategoriaEntity.builder()
                .id(domain.getId())
                .nombreCategoria(domain.getNombreCategoria())
                .build();
    }

    public static SucursalEntity toEntity(Sucursal domain) {
        if (domain == null) return null;
        return SucursalEntity.builder()
                .id(domain.getId())
                .nombreSucursal(domain.getNombreSucursal())
                .build();
    }

    public static ProveedorEntity toEntity(Proveedor domain) {
        if (domain == null) return null;
        return ProveedorEntity.builder()
                .id(domain.getId())
                .ruc(domain.getRuc())
                .razonSocial(domain.getRazonsocial())
                .telefono(domain.getTelefono())
                .email(domain.getEmail())
                .build();
    }

    public static ProductoEntity toEntity(Producto domain) {
        if (domain == null) return null;
        return ProductoEntity.builder()
                .id(domain.getId())
                .categoria(toEntity(domain.getCategoria())) // ◄ Traduce la relación completa de Categoria
                .nombre(domain.getNombre())
                .formaFarmaceutica(domain.getFormaFarmaceutica())
                .presentacion(domain.getPresentacion())
                .unidadInventario(domain.getUnidadInventario())
                .unidadStock(domain.getUnidadStock())
                .unidadesPorBlister(domain.getUnidadesPorBlister())
                .unidadesPorCaja(domain.getUnidadesPorCaja())
                .stockMinimo(domain.getStockMinimo())
                .fiscalizadoDigemid(domain.getFiscalizadoDigemid())
                .registroSanitario(domain.getRegistroSanitario())
                .codigoMedicamento(domain.getCodigoMedicamento())
                .build();
    }

    public static LoteEntity toEntity(Lote domain) {
        if (domain == null) return null;
        return LoteEntity.builder()
                .id(domain.getId())
                .producto(toEntity(domain.getProducto()))
                .proveedor(toEntity(domain.getProveedor()))
                .sucursal(toEntity(domain.getSucursal())) // ◄ Traduce la relación completa de Sucursal
                .codigoLote(domain.getCodigoLote())
                .cantidad(domain.getCantidad())
                .precioVenta(domain.getPrecioVenta())
                .fechaVencimiento(domain.getFechaVencimiento())
                .usuarioRegistro(domain.getUsuarioRegistro())
                .build();
    }

    // =========================================================================
    // 2. DE ENTIDAD JPA A DOMINIO PURO (Para retornar datos al Caso de Uso)
    // =========================================================================
    public static Categoria toDomain(CategoriaEntity entity) {
        if (entity == null) return null;
        return Categoria.builder()
                .id(entity.getId())
                .nombreCategoria(entity.getNombreCategoria())
                .build();
    }

    public static Sucursal toDomain(SucursalEntity entity) {
        if (entity == null) return null;
        return Sucursal.builder()
                .id(entity.getId())
                .nombreSucursal(entity.getNombreSucursal())
                .build();
    }

    public static Proveedor toDomain(ProveedorEntity entity) {
        if (entity == null) return null;
        return Proveedor.builder()
                .id(entity.getId())
                .ruc(entity.getRuc())
                .razonsocial(entity.getRazonSocial())
                .telefono(entity.getTelefono())
                .email(entity.getEmail())
                .build();
    }

    public static Producto toDomain(ProductoEntity entity) {
        if (entity == null) return null;
        return Producto.builder()
                .id(entity.getId())
                .categoria(toDomain(entity.getCategoria())) // ◄ Mapea el dominio de Categoria
                .nombre(entity.getNombre())
                .formaFarmaceutica(entity.getFormaFarmaceutica())
                .presentacion(entity.getPresentacion())
                .unidadInventario(entity.getUnidadInventario())
                .unidadStock(entity.getUnidadStock())
                .unidadesPorBlister(entity.getUnidadesPorBlister())
                .unidadesPorCaja(entity.getUnidadesPorCaja())
                .stockMinimo(entity.getStockMinimo())
                .fiscalizadoDigemid(entity.getFiscalizadoDigemid())
                .registroSanitario(entity.getRegistroSanitario())
                .codigoMedicamento(entity.getCodigoMedicamento())
                .build();
    }

    public static Lote toDomain(LoteEntity entity) {
        if (entity == null) return null;
        return Lote.builder()
                .id(entity.getId())
                .producto(toDomain(entity.getProducto()))
                .proveedor(toDomain(entity.getProveedor()))
                .sucursal(toDomain(entity.getSucursal())) // ◄ Mapea el dominio de Sucursal
                .codigoLote(entity.getCodigoLote())
                .cantidad(entity.getCantidad())
                .precioVenta(entity.getPrecioVenta())
                .fechaVencimiento(entity.getFechaVencimiento())
                .usuarioRegistro(entity.getUsuarioRegistro())
                .build();
    }
}
