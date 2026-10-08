package com.farmacia.fatifarma.inventario.adapters.persistence;

import com.farmacia.fatifarma.inventario.domain.model.Categoria;
import com.farmacia.fatifarma.inventario.domain.model.Producto;
import com.farmacia.fatifarma.inventario.domain.model.TipoMedicamento;
import com.farmacia.fatifarma.inventario.domain.service.InventarioUseCase;
import com.farmacia.fatifarma.inventario.ports.out.InventarioOutputPort;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El detalle farmaceutico se guarda en cascada desde el producto y su tabla exige
 * tipo y laboratorio, asi que estos casos cubren el ida y vuelta contra la base real:
 * sin ellos, un alta o una edicion desde la vista fallarian por restriccion.
 */
@SpringBootTest
@Transactional
class ProductoMedicamentoPersistenciaTest {

    @Autowired
    private InventarioOutputPort outputPort;
    @Autowired
    private SpringDataProductoRepository productoRepository;
    @Autowired
    private SpringDataMedicamentoRepository medicamentoRepository;
    @Autowired
    private EntityManager entityManager;

    @Test
    void unValorNegativoNoLlegaAGuardarseEnLaBase() {
        Producto producto = ProductoDePrueba("NEGATIVOS", "PERSIST-004", TipoMedicamento.GENERICO, "LAB");
        producto.setUnidadesPorBlister(-40);
        producto.setUnidadesPorCaja(-40);
        producto.setStockMinimo(-40);

        InventarioUseCase useCase = new InventarioUseCase(outputPort);
        assertThrows(IllegalArgumentException.class, () -> useCase.registrarProducto(producto));
        entityManager.flush();
        entityManager.clear();

        assertTrue(productoRepository.findAll().stream()
                        .noneMatch(registrado -> "PERSIST-004".equals(registrado.getCodigoMedicamento())),
                "Un producto con cantidades negativas no debe quedar registrado");
        assertTrue(medicamentoRepository.findAll().stream()
                        .noneMatch(detalle -> detalle.getProducto() != null
                                && "PERSIST-004".equals(detalle.getProducto().getCodigoMedicamento())),
                " Tampoco debe quedar creado su detalle farmaceutico");
    }

    @Test
    void ningunaCantidadNegativaLlegaAEscribirseEnLaBase() {
        InventarioUseCase useCase = new InventarioUseCase(outputPort);
        for (Integer negativo : List.of(-1, -40, -999, Integer.MIN_VALUE)) {
            Producto producto = ProductoDePrueba("NEGATIVOS " + negativo, "PERSIST-NEG-" + negativo,
                    TipoMedicamento.GENERICO, "LAB");
            producto.setUnidadesPorBlister(negativo);
            producto.setUnidadesPorCaja(negativo);
            producto.setStockMinimo(negativo);

            assertThrows(IllegalArgumentException.class, () -> useCase.registrarProducto(producto),
                    "Debe rechazar " + negativo);
        }
        entityManager.flush();
        entityManager.clear();

        assertTrue(productoRepository.findAll().stream()
                        .noneMatch(registrado -> registrado.getCodigoMedicamento() != null
                                && registrado.getCodigoMedicamento().startsWith("PERSIST-NEG-")),
                "Ningun producto con cantidad negativa debe quedar registrado");
        assertTrue(medicamentoRepository.findAll().stream()
                        .noneMatch(detalle -> detalle.getProducto() != null
                                && detalle.getProducto().getCodigoMedicamento() != null
                                && detalle.getProducto().getCodigoMedicamento().startsWith("PERSIST-NEG-")),
                "Tampoco debe quedar creado su detalle farmaceutico");
    }

    private Producto ProductoDePrueba(String nombre, String codigo, TipoMedicamento tipo, String laboratorio) {
        return Producto.builder()
                .nombre(nombre)
                .categoria(Categoria.builder().id(1L).build())
                .unidadInventario("Caja")
                .unidadStock("Unidad")
                .stockMinimo(1)
                .fiscalizadoDigemid(false)
                .codigoMedicamento(codigo)
                .tipoMedicamento(tipo)
                .laboratorio(laboratorio)
                .build();
    }

    @Test
    void registraProductoYCreaSuFilaEnMedicamentos() {
        Producto guardado = outputPort.guardarProducto(
                ProductoDePrueba("PARACETAMOL", "PERSIST-001", TipoMedicamento.MARCA, "LABORATORIO SAC"));
        entityManager.flush();
        entityManager.clear();

        Producto leido = InventarioMapper.toDomain(productoRepository.findById(guardado.getId()).orElseThrow());
        assertEquals(TipoMedicamento.MARCA, leido.getTipoMedicamento());
        assertEquals("LABORATORIO SAC", leido.getLaboratorio());

        ProductoEntity conDetalle = productoRepository.findById(guardado.getId()).orElseThrow();
        assertNotNull(conDetalle.getMedicamento(), "findById debe traer el detalle farmaceutico");

        MedicamentoEntity fila = medicamentoRepository.findByProductoId(guardado.getId()).orElseThrow();
        assertEquals(TipoMedicamento.MARCA, fila.getTipo());
        assertEquals("LABORATORIO SAC", fila.getLaboratorio());
    }

    @Test
    void editaProductoSinDuplicarLaFilaDeMedicamentos() {
        Producto guardado = outputPort.guardarProducto(
                ProductoDePrueba("LORATADINA", "PERSIST-002", TipoMedicamento.GENERICO, "LAB INICIAL"));
        entityManager.flush();
        entityManager.clear();
        Long idDetalleOriginal = medicamentoRepository.findByProductoId(guardado.getId()).orElseThrow().getId();

        Producto edicion = ProductoDePrueba("LORATADINA", "PERSIST-002", TipoMedicamento.MARCA, "LAB FINAL");
        edicion.setId(guardado.getId());
        outputPort.guardarProducto(edicion);
        entityManager.flush();
        entityManager.clear();

        Producto leido = InventarioMapper.toDomain(productoRepository.findById(guardado.getId()).orElseThrow());
        assertEquals(TipoMedicamento.MARCA, leido.getTipoMedicamento());
        assertEquals("LAB FINAL", leido.getLaboratorio());
        assertEquals(1, medicamentoRepository.countByProductoId(guardado.getId()),
                "La edicion debe modificar la fila existente, no crear otra");
        assertEquals(idDetalleOriginal, medicamentoRepository.findByProductoId(guardado.getId()).orElseThrow().getId(),
                "La edicion debe conservar el detalle ya registrado");
    }

    @Test
    void listarProductosIncluyeTipoYLaboratorio() {
        outputPort.guardarProducto(
                ProductoDePrueba("IBUPROFENO", "PERSIST-003", TipoMedicamento.GENERICO, "GENFARMA"));
        entityManager.flush();
        entityManager.clear();

        Producto encontrado = productoRepository.findAll().stream()
                .map(InventarioMapper::toDomain)
                .filter(producto -> "PERSIST-003".equals(producto.getCodigoMedicamento()))
                .findFirst()
                .orElseThrow();
        assertEquals(TipoMedicamento.GENERICO, encontrado.getTipoMedicamento());
        assertEquals("GENFARMA", encontrado.getLaboratorio());
    }
}