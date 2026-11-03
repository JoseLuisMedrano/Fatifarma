package com.farmacia.fatifarma.inventario.domain.service;

import com.farmacia.fatifarma.inventario.domain.model.Lote;
import com.farmacia.fatifarma.inventario.domain.model.Producto;
import com.farmacia.fatifarma.inventario.domain.model.Proveedor;
import com.farmacia.fatifarma.inventario.domain.model.Sucursal;
import com.farmacia.fatifarma.inventario.ports.out.InventarioOutputPort;
import com.farmacia.fatifarma.seguridad.domain.model.AccesoDenegadoException;
import com.farmacia.fatifarma.seguridad.domain.model.Actor;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Control contra IDOR en inventario: el lote de una sucursal no se puede mover a otra sin
 * ser propietario y la atribucion del lote sale de la sesion.
 */
class InventarioUseCaseAutorizacionTest {

    private static final Actor FARMACEUTICO = new Actor(3L, "farmaceutica@fatifarma.pe", "FARMACEUTICO");
    private static final Actor PROPIETARIO = new Actor(1L, "propietario@fatifarma.pe", "PROPIETARIO");

    @Test
    void elLoteRegistradoQuedaAtribuidoAlUsuarioDeLaSesion() {
        InventarioOutputPort puerto = mock(InventarioOutputPort.class);
        Lote lote = lote(1L, 2L);
        lote.setUsuarioRegistro("administrador");
        when(puerto.guardarLote(lote)).thenReturn(lote);
        when(puerto.buscarProductoPorId(1L)).thenReturn(Optional.of(Producto.builder().id(1L).build()));

        InventarioUseCase caso = new InventarioUseCase(puerto);
        assertSame(lote, caso.ingresarLote(lote, FARMACEUTICO));

        assertEquals("farmaceutica@fatifarma.pe", lote.getUsuarioRegistro(),
                "El usuario que registra el lote debe ser el de la sesion");
    }

    @Test
    void nadiePuedeMoverUnLoteAOtraSucursalSalvoElPropietario() {
        InventarioOutputPort puerto = mock(InventarioOutputPort.class);
        when(puerto.buscarLotePorId(5L)).thenReturn(Optional.of(lote(5L, 1L)));
        when(puerto.buscarProductoPorId(1L)).thenReturn(Optional.of(Producto.builder().id(1L).build()));
        Lote solicitado = lote(5L, 2L);

        InventarioUseCase caso = new InventarioUseCase(puerto);
        AccesoDenegadoException error = assertThrows(AccesoDenegadoException.class,
                () -> caso.actualizarLote(solicitado, FARMACEUTICO));

        assertEquals("Solo el propietario puede mover un lote de una sucursal a otra.", error.getMessage());
        verify(puerto, never()).guardarLote(solicitado);
    }

    @Test
    void elPropietarioSiPuedeMoverElLoteDeSucursal() {
        InventarioOutputPort puerto = mock(InventarioOutputPort.class);
        when(puerto.buscarLotePorId(5L)).thenReturn(Optional.of(lote(5L, 1L)));
        when(puerto.buscarProductoPorId(1L)).thenReturn(Optional.of(Producto.builder().id(1L).build()));
        Lote solicitado = lote(5L, 2L);
        when(puerto.guardarLote(solicitado)).thenReturn(solicitado);

        assertSame(solicitado, new InventarioUseCase(puerto).actualizarLote(solicitado, PROPIETARIO));
    }

    @Test
    void actualizarUnLoteDeSuPropiaSucursalNoRequiereSerPropietario() {
        InventarioOutputPort puerto = mock(InventarioOutputPort.class);
        when(puerto.buscarLotePorId(5L)).thenReturn(Optional.of(lote(5L, 2L)));
        Lote solicitado = lote(5L, 2L);
        solicitado.setPrecioVenta(new BigDecimal("15.00"));
        when(puerto.buscarProductoPorId(1L)).thenReturn(Optional.of(Producto.builder().id(1L).build()));
        when(puerto.guardarLote(solicitado)).thenReturn(solicitado);

        assertSame(solicitado, new InventarioUseCase(puerto).actualizarLote(solicitado, FARMACEUTICO));
    }

    @Test
    void sinSesionNoSePuedeOperarSobreLotes() {
        InventarioUseCase caso = new InventarioUseCase(mock(InventarioOutputPort.class));

        assertThrows(AccesoDenegadoException.class, () -> caso.ingresarLote(lote(null, 2L), null));
        assertThrows(AccesoDenegadoException.class, () -> caso.actualizarLote(lote(5L, 2L), null));
        assertThrows(AccesoDenegadoException.class, () -> caso.listarLotesPorSucursal(1L, null));
    }

    private Lote lote(Long id, Long sucursalId) {
        return Lote.builder()
                .id(id)
                .producto(Producto.builder().id(1L).build())
                .sucursal(Sucursal.builder().id(sucursalId).build())
                .proveedor(Proveedor.builder().id(3L).build())
                .codigoLote("LOTE-01")
                .cantidad(5)
                .precioVenta(new BigDecimal("10.00"))
                .fechaVencimiento(LocalDate.now().plusYears(1))
                .usuarioRegistro("farmaceutica@fatifarma.pe")
                .build();
    }
}