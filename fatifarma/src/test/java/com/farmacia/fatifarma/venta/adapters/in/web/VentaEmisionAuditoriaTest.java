package com.farmacia.fatifarma.venta.adapters.in.web;

import com.farmacia.fatifarma.auditoria.adapters.in.web.AuditoriaInterceptor;
import com.farmacia.fatifarma.auditoria.adapters.out.persistence.RegistroAuditoriaEntity;
import com.farmacia.fatifarma.auditoria.adapters.out.persistence.RegistroAuditoriaRepository;
import com.farmacia.fatifarma.auditoria.application.AuditoriaService;
import com.farmacia.fatifarma.seguridad.adapters.out.security.JwtAuthenticationFilter;
import com.farmacia.fatifarma.seguridad.domain.model.Actor;
import com.farmacia.fatifarma.venta.domain.model.Cliente;
import com.farmacia.fatifarma.venta.domain.model.Comprobante;
import com.farmacia.fatifarma.venta.domain.model.DetalleVenta;
import com.farmacia.fatifarma.venta.domain.model.EtapaVenta;
import com.farmacia.fatifarma.venta.domain.model.Venta;
import com.farmacia.fatifarma.venta.domain.service.VentasUseCase;
import com.farmacia.fatifarma.venta.ports.out.VentasOutputPort;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class VentaEmisionAuditoriaTest {
    private static final Actor ACTOR = new Actor(18L, "cajero@fatifarma.pe", "FARMACEUTICO");

    @Test
    void emiteBoletaYGuardaLaOperacionEnLaBitacora() throws Exception {
        verificarEmisionYAuditoria("BOLETA", "B001-PRUEBA", null, null);
    }

    @Test
    void emiteFacturaConDatosFiscalesYGuardaLaOperacionEnLaBitacora() throws Exception {
        verificarEmisionYAuditoria(
                "FACTURA", "F001-PRUEBA", "20100070970", "DISTRIBUIDORA FARMA S.A.");
    }

    @Test
    void registraEnLaBitacoraUnaFacturaRechazadaSinPersistirLaVenta() throws Exception {
        VentasOutputPort ventasOutputPort = mock(VentasOutputPort.class);
        VentaController controller = new VentaController(new VentasUseCase(ventasOutputPort));
        ReflectionTestUtils.setField(controller, "objectMapper", new ObjectMapper());
        MockHttpServletRequest request = solicitudVenta();

        ResponseEntity<?> respuesta = controller.registrarVenta(
                new ObjectMapper().writeValueAsString(
                        venta("FACTURA", "F002-PRUEBA", "20100070971", "DISTRIBUIDORA FARMA S.A.")),
                null,
                ACTOR,
                request);

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        verify(ventasOutputPort, org.mockito.Mockito.never())
                .guardar(any(Venta.class), org.mockito.ArgumentMatchers.<Consumer<EtapaVenta>>any());

        RegistroAuditoriaRepository auditoriaRepository = mock(RegistroAuditoriaRepository.class);
        List<RegistroAuditoriaEntity> registros = registrarAuditoria(
                auditoriaRepository, request, HttpStatus.BAD_REQUEST.value());
        assertEquals(List.of("SOLICITUD_RECIBIDA", "EMISION_RECHAZADA"),
                registros.stream().map(RegistroAuditoriaEntity::getEtapa).toList());
        assertEquals(2, registros.size());
        assertEquals("ERROR", registros.get(1).getResultado());
        assertTrue(registros.stream().allMatch(registro ->
                "FACTURA".equals(registro.getTipoComprobante())
                        && registro.getReferenciaId() == null
                        && HttpStatus.BAD_REQUEST.value() == registro.getCodigoRespuesta()));
        RegistroAuditoriaEntity registro = registros.get(registros.size() - 1);
        assertEquals(ACTOR.getUsuarioId(), registro.getActorId());
        assertEquals("FACTURA", registro.getTipoComprobante());
        assertNull(registro.getReferenciaId());
        assertEquals(HttpStatus.BAD_REQUEST.value(), registro.getCodigoRespuesta());
    }

    private void verificarEmisionYAuditoria(
            String tipo, String serie, String ruc, String razonSocial) throws Exception {
        VentasOutputPort ventasOutputPort = mock(VentasOutputPort.class);
        when(ventasOutputPort.precioPorPresentacion(42L, "UNIDAD"))
                .thenReturn(Optional.of(new BigDecimal("2.50")));
        when(ventasOutputPort.guardar(
                any(Venta.class), org.mockito.ArgumentMatchers.<Consumer<EtapaVenta>>any()))
                .thenAnswer(invocacion -> {
            Consumer<EtapaVenta> registrarEtapa = invocacion.getArgument(1);
            registrarEtapa.accept(EtapaVenta.STOCK_VALIDADO_Y_ACTUALIZADO);
            registrarEtapa.accept(EtapaVenta.VENTA_CABECERA_GUARDADA);
            registrarEtapa.accept(EtapaVenta.DETALLES_GUARDADOS);
            registrarEtapa.accept(EtapaVenta.COMPROBANTE_GUARDADO);
            Venta venta = invocacion.getArgument(0);
            venta.setId(73L);
            return venta;
        });

        VentaController controller = new VentaController(new VentasUseCase(ventasOutputPort));
        ReflectionTestUtils.setField(controller, "objectMapper", new ObjectMapper());
        MockHttpServletRequest request = solicitudVenta();
        ResponseEntity<?> respuesta = controller.registrarVenta(
                new ObjectMapper().writeValueAsString(venta(tipo, serie, ruc, razonSocial)),
                null,
                ACTOR,
                request);

        assertEquals(HttpStatus.CREATED, respuesta.getStatusCode());
        Venta emitida = (Venta) respuesta.getBody();
        assertNotNull(emitida);
        assertEquals(73L, emitida.getId());
        assertEquals(tipo, emitida.getComprobante().getTipoComprobante());
        assertEquals(serie, emitida.getComprobante().getSerieNumero());
        assertEquals(new BigDecimal("5.00"), emitida.getTotal());
        assertNotNull(emitida.getComprobante().getFechaEmision());
        assertEquals(ruc, emitida.getComprobante().getRucFactura());
        assertEquals(razonSocial, emitida.getComprobante().getRazonSocialFactura());
        verify(ventasOutputPort).guardar(
                any(Venta.class), org.mockito.ArgumentMatchers.<Consumer<EtapaVenta>>any());

        RegistroAuditoriaRepository auditoriaRepository = mock(RegistroAuditoriaRepository.class);
        List<RegistroAuditoriaEntity> registros = registrarAuditoria(
                auditoriaRepository, request, respuesta.getStatusCode().value());
        assertEquals(List.of(
                        "SOLICITUD_RECIBIDA",
                        "VALIDACION_NEGOCIO_COMPLETADA",
                        "STOCK_VALIDADO_Y_ACTUALIZADO",
                        "VENTA_CABECERA_GUARDADA",
                        "DETALLES_GUARDADOS",
                        "COMPROBANTE_GUARDADO",
                        "EMISION_COMPLETADA"),
                registros.stream().map(RegistroAuditoriaEntity::getEtapa).toList());
        assertEquals(7, registros.size());
        for (RegistroAuditoriaEntity evento : registros) {
            assertEquals(ACTOR.getUsuarioId(), evento.getActorId());
            assertEquals(tipo, evento.getTipoComprobante());
            assertEquals(73L, evento.getReferenciaId());
            assertEquals(HttpStatus.CREATED.value(), evento.getCodigoRespuesta());
        }
        RegistroAuditoriaEntity registro = registros.get(registros.size() - 1);
        assertNotNull(registro.getFechaHora());
        assertEquals(ACTOR.getUsuarioId(), registro.getActorId());
        assertEquals(ACTOR.getEmail(), registro.getActorEmail());
        assertEquals("POST", registro.getMetodoHttp());
        assertEquals("/api/v1/ventas", registro.getRecurso());
        assertEquals(tipo, registro.getTipoComprobante());
        assertEquals(73L, registro.getReferenciaId());
        assertEquals(HttpStatus.CREATED.value(), registro.getCodigoRespuesta());
    }

    private MockHttpServletRequest solicitudVenta() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(JwtAuthenticationFilter.ATRIBUTO_ACTOR, ACTOR);
        request.setMethod("POST");
        request.setRequestURI("/api/v1/ventas");
        request.setRemoteAddr("127.0.0.1");
        request.addHeader("User-Agent", "VentaEmisionAuditoriaTest");
        return request;
    }

    private List<RegistroAuditoriaEntity> registrarAuditoria(
            RegistroAuditoriaRepository auditoriaRepository,
            MockHttpServletRequest request,
            int codigoRespuesta) {
        MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(codigoRespuesta);

        new AuditoriaInterceptor(new AuditoriaService(auditoriaRepository))
                .afterCompletion(request, response, new Object(), null);

        org.mockito.ArgumentCaptor<RegistroAuditoriaEntity> registro =
                org.mockito.ArgumentCaptor.forClass(RegistroAuditoriaEntity.class);
        verify(auditoriaRepository, atLeastOnce()).save(registro.capture());
        return registro.getAllValues();
    }

    private Venta venta(String tipo, String serie, String ruc, String razonSocial) {
        return Venta.builder()
                .sucursal(com.farmacia.fatifarma.inventario.domain.model.Sucursal.builder()
                        .id(3L)
                        .build())
                .cliente(Cliente.builder()
                        .tipoDocumento("DNI")
                        .numeroDocumento("70000001")
                        .nombreCompleto("Cliente de prueba")
                        .build())
                .comprobante(Comprobante.builder()
                        .tipoComprobante(tipo)
                        .serieNumero(serie)
                        .rucFactura(ruc)
                        .razonSocialFactura(razonSocial)
                        .build())
                .detalles(List.of(DetalleVenta.builder()
                        .loteId(42L)
                        .productoNombre("Medicamento de prueba")
                        .cantidad(2)
                        .precioUnitario(new BigDecimal("999.99"))
                        .presentacionVenta("UNIDAD")
                        .unidadesPorPresentacion(1)
                        .build()))
                .tipoVenta("SIN_RECETA")
                .metodoPago("EFECTIVO")
                .build();
    }
}
