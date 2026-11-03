package com.farmacia.fatifarma.venta.domain.service;

import com.farmacia.fatifarma.inventario.domain.model.Sucursal;
import com.farmacia.fatifarma.seguridad.domain.model.AccesoDenegadoException;
import com.farmacia.fatifarma.seguridad.domain.model.Actor;
import com.farmacia.fatifarma.seguridad.domain.model.Usuario;
import com.farmacia.fatifarma.venta.domain.model.Cliente;
import com.farmacia.fatifarma.venta.domain.model.Comprobante;
import com.farmacia.fatifarma.venta.domain.model.DetalleVenta;
import com.farmacia.fatifarma.venta.domain.model.Venta;
import com.farmacia.fatifarma.venta.ports.out.VentasOutputPort;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Control contra IDOR: un id de venta ajeno no se resuelve y el historico solo devuelve las
 * ventas del propio actor. El propietario es el unico con vision completa.
 */
class VentasUseCaseAutorizacionTest {

    private static final Actor TECNICA = new Actor(7L, "tecnica@fatifarma.pe", "TECNICA");
    private static final Actor FARMACEUTICA = new Actor(3L, "farmaceutica@fatifarma.pe", "FARMACEUTICO");
    private static final Actor PROPIETARIO = new Actor(1L, "propietario@fatifarma.pe", "PROPIETARIO");

    @Test
    void unaVentaAjenaSeResuelveComoInexistente() {
        VentasOutputPort puerto = mock(VentasOutputPort.class);
        when(puerto.buscarPorId(1L)).thenReturn(ventaDe(99L));

        assertNull(new VentasUseCase(puerto).buscarVentaPorId(1L, TECNICA),
                "Una venta de otro usuario no debe entregarse");
    }

    @Test
    void elDueñoSiPuedeLeerSuPropiaVenta() {
        VentasOutputPort puerto = mock(VentasOutputPort.class);
        Venta venta = ventaDe(7L);
        when(puerto.buscarPorId(1L)).thenReturn(venta);

        assertSame(venta, new VentasUseCase(puerto).buscarVentaPorId(1L, TECNICA));
    }

    @Test
    void elPropietarioPuedeLeerLaVentaDeCualquiera() {
        VentasOutputPort puerto = mock(VentasOutputPort.class);
        Venta venta = ventaDe(99L);
        when(puerto.buscarPorId(1L)).thenReturn(venta);

        assertSame(venta, new VentasUseCase(puerto).buscarVentaPorId(1L, PROPIETARIO));
    }

    @Test
    void unaVentaQueNoExisteSeDevuelveNula() {
        VentasOutputPort puerto = mock(VentasOutputPort.class);
        when(puerto.buscarPorId(5L)).thenReturn(null);

        assertNull(new VentasUseCase(puerto).buscarVentaPorId(5L, TECNICA));
    }

    @Test
    void elHistoricoDeUnNoPropietarioTraeSoloSusVentas() {
        VentasOutputPort puerto = mock(VentasOutputPort.class);
        when(puerto.obtenerPorUsuario(7L)).thenReturn(List.of(ventaDe(7L)));

        List<Venta> historial = new VentasUseCase(puerto).listarHistorialVentas(TECNICA);

        assertEquals(1, historial.size());
        verify(puerto).obtenerPorUsuario(7L);
        verify(puerto, never()).obtenerTodas();
    }

    @Test
    void elHistoricoDelPropietarioTraeTodasLasVentas() {
        VentasOutputPort puerto = mock(VentasOutputPort.class);
        when(puerto.obtenerTodas()).thenReturn(List.of(ventaDe(7L), ventaDe(9L)));

        assertEquals(2, new VentasUseCase(puerto).listarHistorialVentas(PROPIETARIO).size());
        verify(puerto).obtenerTodas();
        verify(puerto, never()).obtenerPorUsuario(any());
    }

    @Test
    void laFarmaceuticaTampocoPuedeVerVentasDeOtras() {
        VentasOutputPort puerto = mock(VentasOutputPort.class);
        when(puerto.obtenerPorUsuario(3L)).thenReturn(List.of(ventaDe(3L)));
        when(puerto.buscarPorId(1L)).thenReturn(ventaDe(7L));

        VentasUseCase caso = new VentasUseCase(puerto);
        assertNull(caso.buscarVentaPorId(1L, FARMACEUTICA));
        assertEquals(1, caso.listarHistorialVentas(FARMACEUTICA).size());
    }

    @Test
    void laVentaSeAtribuyeAlUsuarioDeLaSesionYNoAlDelCuerpo() {
        VentasOutputPort puerto = mock(VentasOutputPort.class);
        Venta venta = ventaDe(99L);
        when(puerto.guardar(any())).thenAnswer(invocacion -> invocacion.getArgument(0));
        when(puerto.precioPorPresentacion(1L, "UNIDAD")).thenReturn(Optional.of(new BigDecimal("10.00")));

        Venta guardada = new VentasUseCase(puerto).registrarVenta(venta, TECNICA);

        assertNotNull(guardada.getUsuario());
        assertEquals(7L, guardada.getUsuario().getId(), "El usuario de la venta debe ser el de la sesion");
        assertEquals("TECNICA", guardada.getUsuario().getRol().getNombrerol());
    }

    @Test
    void sinSesionNoSePuedeOperar() {
        VentasUseCase caso = new VentasUseCase(mock(VentasOutputPort.class));

        assertThrows(AccesoDenegadoException.class, () -> caso.registrarVenta(ventaDe(1L), null));
        assertThrows(AccesoDenegadoException.class, () -> caso.buscarVentaPorId(1L, new Actor(null, "x@y.pe", "TECNICA")));
        assertThrows(AccesoDenegadoException.class, () -> caso.listarHistorialVentas(null));
    }

    private Venta ventaDe(Long usuarioId) {
        return Venta.builder()
                .usuario(Usuario.builder().id(usuarioId).build())
                .sucursal(Sucursal.builder().id(1L).build())
                .cliente(Cliente.builder().tipoDocumento("DNI").numeroDocumento("70000001").nombreCompleto("Cliente").build())
                .comprobante(Comprobante.builder().tipoComprobante("BOLETA").serieNumero("B001-1").build())
                .detalles(List.of(DetalleVenta.builder()
                        .loteId(1L).productoNombre("Paracetamol").cantidad(1).precioUnitario(new BigDecimal("10.00"))
                        .presentacionVenta("UNIDAD").unidadesPorPresentacion(1).build()))
                .tipoVenta("SIN_RECETA")
                .metodoPago("EFECTIVO")
                .build();
    }
}