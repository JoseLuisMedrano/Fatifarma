package com.farmacia.fatifarma.inventario.adapters.persistence;

import com.farmacia.fatifarma.inventario.domain.model.Lote;
import com.farmacia.fatifarma.inventario.domain.model.Producto;
import com.farmacia.fatifarma.inventario.domain.model.Proveedor;
import com.farmacia.fatifarma.inventario.domain.model.Categoria;
import com.farmacia.fatifarma.inventario.domain.model.Sucursal;
import com.farmacia.fatifarma.inventario.ports.out.InventarioOutputPort;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class MySQLInventarioAdapter implements InventarioOutputPort {
    private final SpringDataProductoRepository productoRepository;
    private final SpringDataProveedorRepository proveedorRepository;
    private final SpringDataLoteRepository loteRepository;
    private final SpringDataCategoriaRepository categoriaRepository;
    private final SpringDataSucursalRepository sucursalRepository;

    public MySQLInventarioAdapter(SpringDataProductoRepository productoRepository,
                                  SpringDataProveedorRepository proveedorRepository,
                                  SpringDataLoteRepository loteRepository,
                                  SpringDataCategoriaRepository categoriaRepository,
                                  SpringDataSucursalRepository sucursalRepository) {
        this.productoRepository = productoRepository;
        this.proveedorRepository = proveedorRepository;
        this.loteRepository = loteRepository;
        this.categoriaRepository = categoriaRepository;
        this.sucursalRepository = sucursalRepository;
    }

    @Override
    public Producto guardarProducto(Producto producto) {
        return InventarioMapper.toDomain(productoRepository.save(InventarioMapper.toEntity(producto)));
    }

    @Override
    public Lote guardarLote(Lote lote) {
        return InventarioMapper.toDomain(loteRepository.save(InventarioMapper.toEntity(lote)));
    }

    @Override
    public Proveedor guardarProveedor(Proveedor proveedor) {
        return InventarioMapper.toDomain(proveedorRepository.save(InventarioMapper.toEntity(proveedor)));
    }

    @Override
    public Optional<Proveedor> buscarProveedorPorId(Long id) {
        return proveedorRepository.findById(id).map(InventarioMapper::toDomain);
    }

    @Override
    public List<Producto> obtenerTodosLosProductos() {
        return productoRepository.findAll().stream().map(InventarioMapper::toDomain).toList();
    }

    @Override
    public List<Lote> obtenerLotesPorSucursal(Long sucursalId) {
        return loteRepository.findBySucursalId(sucursalId).stream().map(InventarioMapper::toDomain).toList();
    }

    @Override
    public Optional<Producto> buscarProductoPorId(Long id) {
        return productoRepository.findById(id).map(InventarioMapper::toDomain);
    }

    @Override
    public Optional<Lote> buscarLotePorId(Long id) {
        return loteRepository.findById(id).map(InventarioMapper::toDomain);
    }

    @Override
    public List<Categoria> obtenerTodasLasCategorias() {
        return categoriaRepository.findAll().stream().map(InventarioMapper::toDomain).toList();
    }

    @Override
    public Categoria guardarCategoria(Categoria categoria) {
        return InventarioMapper.toDomain(categoriaRepository.save(InventarioMapper.toEntity(categoria)));
    }

    @Override
    public List<Sucursal> obtenerTodasLasSucursales() {
        return sucursalRepository.findAll().stream().map(InventarioMapper::toDomain).toList();
    }

    @Override
    public List<Proveedor> obtenerTodosLosProveedores() {
        return proveedorRepository.findAll().stream().map(InventarioMapper::toDomain).toList();
    }
}
