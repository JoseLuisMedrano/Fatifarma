package com.farmacia.fatifarma.venta.adapters.out.persistence;

import com.farmacia.fatifarma.inventario.adapters.persistence.LoteEntity;
import com.farmacia.fatifarma.inventario.adapters.persistence.SpringDataLoteRepository;
import com.farmacia.fatifarma.inventario.domain.model.Sucursal;
import com.farmacia.fatifarma.seguridad.domain.model.Actor;
import com.farmacia.fatifarma.seguridad.domain.model.Usuario;
import com.farmacia.fatifarma.venta.domain.model.Cliente;
import com.farmacia.fatifarma.venta.domain.model.Comprobante;
import com.farmacia.fatifarma.venta.domain.model.DetalleVenta;
import com.farmacia.fatifarma.venta.domain.model.Venta;
import com.farmacia.fatifarma.venta.ports.in.VentasInputPort;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Registro de venta de punta a punta: cabecera, lineas de detalle y comprobante con su
 * detalle. detalle_ventas.venta_id es NOT NULL, asi que si la linea no se enlaza con su
 * cabecera el INSERT falla y no se vende nada.
 */
@SpringBootTest
@Transactional
class VentaRegistroTest {

    /** Sesion simulada: la venta se atribuye a este usuario, no al que envíe el cuerpo. */
    private static final Actor ACTOR = new Actor(1L, "propietario@fatifarma.pe", "PROPIETARIO");

    @Autowired
    private VentasInputPort ventasInputPort;
    @Autowired
    private SpringDataLoteRepository loteRepository;
    @Autowired
    private EntityManager entityManager;

    @Test
    void unaBoletaSeRegistraConSusLineasYSinEmisor() {
        LoteEntity lote = loteVigente();
        int unidades = Math.min(2, lote.getCantidad());
        int stockInicial = lote.getCantidad();
        Venta venta = registrar("B010-REGISTRO", "BOLETA", lote, unidades);

        assertNotNull(venta.getId(), "La venta debe quedar registrada");
        assertEquals(1, venta.getDetalles().size());
        assertEquals(lote.getPrecioVenta().multiply(BigDecimal.valueOf(unidades)), venta.getTotal(),
                "El total conserva precisión decimal al multiplicar precio por cantidad");

        entityManager.flush();
        entityManager.clear();

        long lineas = entityManager.createQuery(
                        "SELECT COUNT(d) FROM DetalleVentaEntity d WHERE d.venta.id = :ventaId", Long.class)
                .setParameter("ventaId", venta.getId())
                .getSingleResult();
        assertEquals(1, lineas, "La linea de detalle debe quedar enlazada a su venta");

        assertNotNull(entityManager.find(BoletaEntity.class, venta.getComprobante().getId()),
                "La boleta debe tener su detalle");
        assertEquals(stockInicial - unidades,
                entityManager.find(LoteEntity.class, lote.getId()).getCantidad(),
                "La venta debe descontar el stock del lote");
    }

    @Test
    void unaFacturaSeRegistraConRucYRazonSocial() {
        LoteEntity lote = loteVigente();
        Venta venta = registrar("F010-REGISTRO", "FACTURA", lote, 1);

        assertNotNull(venta.getId());
        assertEquals("20512345678", venta.getComprobante().getRucFactura());
        assertEquals("DISTRIBUIDORA FARMA S.A.", venta.getComprobante().getRazonSocialFactura());

        entityManager.flush();
        entityManager.clear();

        FacturaEntity factura = entityManager.find(FacturaEntity.class, venta.getComprobante().getId());
        assertNotNull(factura, "La factura debe tener su detalle");
        assertEquals("20512345678", factura.getRuc());
    }

    @Test
    void unaVentaSinStockSuficienteSeRechaza() {
        LoteEntity lote = loteVigente();
        int stock = lote.getCantidad();

        IllegalArgumentException error = org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> registrar("B011-REGISTRO", "BOLETA", lote, stock + 1));

        assertTrue(error.getMessage().contains("Stock insuficiente"), error.getMessage());
    }

    private Venta registrar(String serieNumero, String tipo, LoteEntity lote, int unidades) {
        Venta venta = Venta.builder()
                .usuario(Usuario.builder().id(1L).build())
                .sucursal(Sucursal.builder().id(lote.getSucursal().getId()).build())
                .cliente(Cliente.builder()
                        .tipoDocumento("DNI")
                        .numeroDocumento(serieNumero)
                        .nombreCompleto("Cliente " + serieNumero)
                        .build())
                .comprobante(Comprobante.builder()
                        .tipoComprobante(tipo)
                        .serieNumero(serieNumero)
                        .rucFactura("FACTURA".equals(tipo) ? "20512345678" : null)
                        .razonSocialFactura("FACTURA".equals(tipo) ? "DISTRIBUIDORA FARMA S.A." : null)
                        .build())
                .detalles(List.of(DetalleVenta.builder()
                        .loteId(lote.getId())
                        .productoNombre(lote.getProducto().getNombre())
                        .cantidad(unidades)
                        .precioUnitario(lote.getPrecioVenta())
                        .presentacionVenta("UNIDAD")
                        .unidadesPorPresentacion(1)
                        .build()))
                .tipoVenta("SIN_RECETA")
                .metodoPago("EFECTIVO")
                .build();
        return ventasInputPort.registrarVenta(venta, ACTOR);
    }

    private LoteEntity loteVigente() {
        LoteEntity lote = loteRepository.findAll().stream()
                .filter(l -> l.getCantidad() > 0)
                .filter(l -> l.getFechaVencimiento() != null && !l.getFechaVencimiento().isBefore(LocalDate.now()))
                .findFirst()
                .orElse(null);
        assumeTrue(lote != null, "Se necesita un lote vigente con stock para registrar la venta");
        return lote;
    }
}