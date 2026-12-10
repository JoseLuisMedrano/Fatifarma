package com.farmacia.fatifarma.auditoria.application;

import com.farmacia.fatifarma.auditoria.adapters.out.persistence.RegistroAuditoriaEntity;
import com.farmacia.fatifarma.auditoria.adapters.out.persistence.RegistroAuditoriaRepository;
import com.farmacia.fatifarma.seguridad.adapters.out.security.JwtAuthenticationFilter;
import com.farmacia.fatifarma.seguridad.domain.model.Actor;
import com.farmacia.fatifarma.venta.domain.model.EtapaVenta;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class AuditoriaRegistroEtapasVentaTest {
    @Test
    void persisteEnOrdenLasSieteEtapasDeUnaFactura() {
        RegistroAuditoriaRepository repository = mock(RegistroAuditoriaRepository.class);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(JwtAuthenticationFilter.ATRIBUTO_ACTOR,
                new Actor(18L, "cajero@fatifarma.pe", "FARMACEUTICO"));
        request.setRequestURI("/api/v1/ventas");
        request.setMethod("POST");
        AuditoriaContexto.tipoComprobante(request, "FACTURA");
        AuditoriaContexto.referenciaId(request, 9001L);

        List<EtapaVenta> etapas = List.of(
                EtapaVenta.SOLICITUD_RECIBIDA,
                EtapaVenta.VALIDACION_NEGOCIO_COMPLETADA,
                EtapaVenta.STOCK_VALIDADO_Y_ACTUALIZADO,
                EtapaVenta.VENTA_CABECERA_GUARDADA,
                EtapaVenta.DETALLES_GUARDADOS,
                EtapaVenta.COMPROBANTE_GUARDADO,
                EtapaVenta.EMISION_COMPLETADA);
        etapas.forEach(etapa ->
                AuditoriaContexto.registrarEtapa(request, etapa, "COMPLETADA"));

        MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(201);
        new AuditoriaService(repository).registrar(request, response);

        ArgumentCaptor<RegistroAuditoriaEntity> registros =
                ArgumentCaptor.forClass(RegistroAuditoriaEntity.class);
        verify(repository, times(etapas.size())).save(registros.capture());
        List<RegistroAuditoriaEntity> guardados = registros.getAllValues();

        assertEquals(etapas.stream().map(Enum::name).toList(),
                guardados.stream().map(RegistroAuditoriaEntity::getEtapa).toList());
        for (RegistroAuditoriaEntity registro : guardados) {
            assertNotNull(registro.getFechaHora());
            assertEquals(18L, registro.getActorId());
            assertEquals("FACTURA", registro.getTipoComprobante());
            assertEquals(9001L, registro.getReferenciaId());
            assertEquals("COMPLETADA", registro.getResultado());
            assertEquals(201, registro.getCodigoRespuesta());
        }
    }
}
