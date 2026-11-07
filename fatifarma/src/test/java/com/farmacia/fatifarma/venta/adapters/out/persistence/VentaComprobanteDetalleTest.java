package com.farmacia.fatifarma.venta.adapters.out.persistence;

import com.farmacia.fatifarma.venta.domain.model.Venta;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * El comprobante escrito debe volver a leerse igual: la factura conserva su RUC y su razon
 * social y la boleta no trae nada que no tenga. Si el detalle se perdiera al leer, la
 * venta devuelta por la API no coincidiria con lo guardado.
 */
@SpringBootTest
@Transactional
class VentaComprobanteDetalleTest {

    @Autowired
    private EntityManager entityManager;

    @Test
    void unaFacturaSeVuelveALeerConRucYRazonSocial() {
        VentaEntity venta = guardarVenta("F001-LECTURA", "FACTURA");
        entityManager.persist(FacturaEntity.builder()
                .comprobanteId(venta.getComprobante().getId())
                .comprobante(venta.getComprobante())
                .ruc("20512345678")
                .razonSocial("DISTRIBUIDORA FARMA S.A.")
                .build());
        entityManager.flush();
        entityManager.clear();

        Venta leida = Ventasmapper.toDomain(entityManager.find(VentaEntity.class, venta.getId()));
        assertEquals("20512345678", leida.getComprobante().getRucFactura());
        assertEquals("DISTRIBUIDORA FARMA S.A.", leida.getComprobante().getRazonSocialFactura());
    }

    @Test
    void unaBoletaSeVuelveALeerSinRucYRazonSocial() {
        VentaEntity venta = guardarVenta("B001-LECTURA", "BOLETA");
        entityManager.persist(BoletaEntity.builder()
                .comprobanteId(venta.getComprobante().getId())
                .comprobante(venta.getComprobante())
                .build());
        entityManager.flush();
        entityManager.clear();

        Venta leida = Ventasmapper.toDomain(entityManager.find(VentaEntity.class, venta.getId()));
        assertEquals("BOLETA", leida.getComprobante().getTipoComprobante());
        assertNull(leida.getComprobante().getRucFactura(), "La boleta no lleva emisor");
        assertNull(leida.getComprobante().getRazonSocialFactura(), "La boleta no lleva emisor");
    }

    @Test
    void cadaComprobanteTieneSoloElDetalleQueCorrespondeASuTipo() {
        VentaEntity ventaFactura = guardarVenta("F002-LECTURA", "FACTURA");
        VentaEntity ventaBoleta = guardarVenta("B002-LECTURA", "BOLETA");
        entityManager.persist(FacturaEntity.builder()
                .comprobanteId(ventaFactura.getComprobante().getId())
                .comprobante(ventaFactura.getComprobante())
                .ruc("20600999888")
                .razonSocial("LABORATORIOS MEDICOS E.I.R.L.")
                .build());
        entityManager.persist(BoletaEntity.builder()
                .comprobanteId(ventaBoleta.getComprobante().getId())
                .comprobante(ventaBoleta.getComprobante())
                .build());
        entityManager.flush();
        entityManager.clear();

        assertNotNull(entityManager.find(FacturaEntity.class, ventaFactura.getComprobante().getId()),
                "La factura debe tener su detalle");
        assertNull(entityManager.find(BoletaEntity.class, ventaFactura.getComprobante().getId()),
                "Una factura no debe tener fila en boletas");
        assertNotNull(entityManager.find(BoletaEntity.class, ventaBoleta.getComprobante().getId()),
                "La boleta debe tener su detalle");
        assertNull(entityManager.find(FacturaEntity.class, ventaBoleta.getComprobante().getId()),
                "Una boleta no debe tener fila en facturas");
    }

    private VentaEntity guardarVenta(String serieNumero, String tipo) {
        ClienteEntity cliente = ClienteEntity.builder()
                .tipoDocumento("DNI")
                .numeroDocumento(serieNumero)
                .nombreCompleto("Cliente " + serieNumero)
                .build();
        ComprobanteEntity comprobante = ComprobanteEntity.builder()
                .tipoComprobante(tipo)
                .serieNumero(serieNumero)
                .fechaEmision(LocalDateTime.now())
                .build();
        VentaEntity venta = VentaEntity.builder()
                .usuarioId(1L)
                .sucursalId(1L)
                .cliente(cliente)
                .comprobante(comprobante)
                .detalles(new ArrayList<>())
                .tipoVenta("SIN_RECETA")
                .fechaVenta(LocalDateTime.now())
                .total(new BigDecimal("10.00"))
                .metodoPago("EFECTIVO")
                .build();
        entityManager.persist(cliente);
        entityManager.persist(venta);
        entityManager.flush();
        return venta;
    }
}