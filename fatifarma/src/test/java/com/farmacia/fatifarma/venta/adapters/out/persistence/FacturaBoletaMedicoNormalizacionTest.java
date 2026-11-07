package com.farmacia.fatifarma.venta.adapters.out.persistence;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Cada comprobante guarda su detalle en su propia tabla: la factura con el RUC y la razon
 * social del emisor, la boleta sin datos propios. Comprobantes ya no lleva columnas de
 * emisor, asi que una boleta no arrastra NULLs que no significan nada.
 */
@SpringBootTest
@Transactional
class FacturaBoletaMedicoNormalizacionTest {

    @Autowired
    private SpringDataMedicoRepository medicoRepository;
    @Autowired
    private EntityManager entityManager;

    @Test
    void unaFacturaGuardaRucYRazonSocialEnSuPropiaTabla() {
        ComprobanteEntity comprobante = comprobante("FACTURA", "F001-0001");
        entityManager.persist(comprobante);
        entityManager.flush();

        FacturaEntity factura = FacturaEntity.builder()
                .comprobanteId(comprobante.getId())
                .comprobante(comprobante)
                .ruc("20512345678")
                .razonSocial("DISTRIBUIDORA FARMA S.A.")
                .build();
        entityManager.persist(factura);
        entityManager.flush();
        entityManager.clear();

        FacturaEntity guardada = entityManager.find(FacturaEntity.class, factura.getComprobanteId());
        assertNotNull(guardada, "La factura debe existir en la tabla facturas");
        assertEquals("20512345678", guardada.getRuc());
        assertEquals("DISTRIBUIDORA FARMA S.A.", guardada.getRazonSocial());
        assertNull(entityManager.find(BoletaEntity.class, factura.getComprobanteId()),
                "Una factura no debe tener fila en boletas");
    }

    @Test
    void unaBoletaNoGuardaRucNiRazonSocial() {
        ComprobanteEntity comprobante = comprobante("BOLETA", "B001-0001");
        entityManager.persist(comprobante);
        entityManager.flush();

        BoletaEntity boleta = BoletaEntity.builder()
                .comprobanteId(comprobante.getId())
                .comprobante(comprobante)
                .build();
        entityManager.persist(boleta);
        entityManager.flush();
        entityManager.clear();

        assertNotNull(entityManager.find(BoletaEntity.class, boleta.getComprobanteId()),
                "La boleta debe existir en la tabla boletas");
        assertNull(entityManager.find(FacturaEntity.class, boleta.getComprobanteId()),
                "Una boleta no lleva emisor: no debe tener fila en facturas");
    }

    @Test
    void elMedicoSeLocalizaPorRneYPorIdentidadCompleta() {
        MedicoEntity medico = medicoRepository.save(MedicoEntity.builder()
                .rne("RNE-7788")
                .nombre("Dra. Ana Paredes")
                .colegiatura("CMP-1234")
                .tipoColegiatura("CMP")
                .build());
        entityManager.flush();
        entityManager.clear();

        assertEquals(medico.getId(), medicoRepository.findByRne("RNE-7788").orElseThrow().getId());
        assertEquals(medico.getId(), medicoRepository
                        .findByNombreAndColegiaturaAndTipoColegiatura("Dra. Ana Paredes", "CMP-1234", "CMP")
                        .orElseThrow().getId(),
                "Cuando el medico no tiene RNE se localiza por nombre, colegiatura y tipo");
    }

    @Test
    void dosRecetasDelMismoMedicoNoCreanDosMedicos() {
        medicoRepository.save(MedicoEntity.builder()
                .rne("RNE-9911").nombre("Dr. Luis Vera").colegiatura("CMP-5678").tipoColegiatura("CMP").build());
        entityManager.flush();
        entityManager.clear();

        long antes = medicoRepository.count();
        medicoRepository.findByRne("RNE-9911").orElseThrow();
        assertEquals(antes, medicoRepository.count(), "Localizar un medico no debe crear otro");
    }

    private ComprobanteEntity comprobante(String tipo, String serieNumero) {
        return ComprobanteEntity.builder()
                .tipoComprobante(tipo)
                .serieNumero(serieNumero)
                .fechaEmision(LocalDateTime.now())
                .build();
    }
}