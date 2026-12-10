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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AuditoriaServiceTest {
    @Test
    void persisteActorAccionRecursoEstatusSinRegistrarParametros() {
        RegistroAuditoriaRepository repository = mock(RegistroAuditoriaRepository.class);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(JwtAuthenticationFilter.ATRIBUTO_ACTOR,
                new Actor(12L, "farmacia@example.com", "FARMACEUTICO"));
        AuditoriaContexto.tipoComprobante(request, "FACTURA");
        AuditoriaContexto.referenciaId(request, 31L);
        AuditoriaContexto.registrarEtapa(
                request, EtapaVenta.COMPROBANTE_GUARDADO, "COMPLETADA");
        request.setRequestURI("/api/v1/ventas/31");
        request.setMethod("POST");
        request.setRemoteAddr("127.0.0.1");
        request.addHeader("User-Agent", "test-agent");
        MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(201);

        new AuditoriaService(repository).registrar(request, response);

        ArgumentCaptor<RegistroAuditoriaEntity> registro =
                ArgumentCaptor.forClass(RegistroAuditoriaEntity.class);
        verify(repository).save(registro.capture());
        assertEquals(12L, registro.getValue().getActorId());
        assertEquals("farmacia@example.com", registro.getValue().getActorEmail());
        assertEquals("FARMACEUTICO", registro.getValue().getActorRol());
        assertEquals("POST", registro.getValue().getMetodoHttp());
        assertEquals("/api/v1/ventas/31", registro.getValue().getRecurso());
        assertEquals("COMPROBANTE_GUARDADO", registro.getValue().getEtapa());
        assertEquals("COMPLETADA", registro.getValue().getResultado());
        assertEquals("FACTURA", registro.getValue().getTipoComprobante());
        assertEquals(31L, registro.getValue().getReferenciaId());
        assertEquals(201, registro.getValue().getCodigoRespuesta());
    }

    @Test
    void rechazaLimiteFueraDelRangoAntesDeConsultarLaBase() {
        RegistroAuditoriaRepository repository = mock(RegistroAuditoriaRepository.class);

        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> new AuditoriaService(repository).listar(501));

        verify(repository, org.mockito.Mockito.never()).findAllByOrderByFechaHoraDesc(any());
    }
}
