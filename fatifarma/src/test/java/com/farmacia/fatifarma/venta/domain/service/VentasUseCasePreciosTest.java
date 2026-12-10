package com.farmacia.fatifarma.venta.domain.service;

import com.farmacia.fatifarma.inventario.domain.model.Sucursal;
import com.farmacia.fatifarma.seguridad.domain.model.Actor;
import com.farmacia.fatifarma.venta.domain.model.Cliente;
import com.farmacia.fatifarma.venta.domain.model.Comprobante;
import com.farmacia.fatifarma.venta.domain.model.DetalleVenta;
import com.farmacia.fatifarma.venta.domain.model.Venta;
import com.farmacia.fatifarma.venta.ports.out.VentasOutputPort;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class VentasUseCasePreciosTest {

    private static final Actor PROPIETARIO = new Actor(1L, "propietario@fatifarma.pe", "PROPIETARIO");

    @Test
    void rechazaDniQueNoTieneOchoDigitos() {
        VentasOutputPort puerto = mock(VentasOutputPort.class);
        Venta venta = venta(DetalleVenta.builder()
                .loteId(8L)
                .productoNombre("Medicamento")
                .cantidad(1)
                .precioUnitario(new BigDecimal("1.00"))
                .presentacionVenta("UNIDAD")
                .unidadesPorPresentacion(1)
                .build());
        venta.getCliente().setNumeroDocumento("1234");

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> new VentasUseCase(puerto).registrarVenta(venta, PROPIETARIO));

        assertEquals("El DNI debe contener exactamente 8 dígitos.", error.getMessage());
    }

    @Test
    void rechazaRucConDigitoVerificadorIncorrecto() {
        VentasOutputPort puerto = mock(VentasOutputPort.class);
        Venta venta = venta(DetalleVenta.builder()
                .loteId(8L)
                .productoNombre("Medicamento")
                .cantidad(1)
                .precioUnitario(new BigDecimal("1.00"))
                .presentacionVenta("UNIDAD")
                .unidadesPorPresentacion(1)
                .build());
        venta.getCliente().setTipoDocumento("RUC");
        venta.getCliente().setNumeroDocumento("20100070971");

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> new VentasUseCase(puerto).registrarVenta(venta, PROPIETARIO));

        assertEquals("El RUC no es válido; revisa sus 11 dígitos.", error.getMessage());
    }

    @Test
    void usaPrecioDelLoteYCalculaTotalDecimalExacto() {
        VentasOutputPort puerto = mock(VentasOutputPort.class);
        when(puerto.precioPorPresentacion(8L, "BLISTER")).thenReturn(Optional.of(new BigDecimal("1.01")));
        when(puerto.guardar(any())).thenAnswer(invocacion -> invocacion.getArgument(0));
        DetalleVenta detalle = DetalleVenta.builder()
                .loteId(8L)
                .productoNombre("Medicamento")
                .cantidad(3)
                .precioUnitario(new BigDecimal("999.99"))
                .presentacionVenta("BLISTER")
                .unidadesPorPresentacion(10)
                .build();

        Venta registrada = new VentasUseCase(puerto).registrarVenta(venta(detalle), PROPIETARIO);

        assertEquals(new BigDecimal("1.01"), registrada.getDetalles().get(0).getPrecioUnitario());
        assertEquals(new BigDecimal("3.03"), registrada.getTotal());
        verify(puerto).precioPorPresentacion(8L, "BLISTER");
    }

    @Test
    void rechazaUnaPresentacionQueNoTienePrecioEnElLote() {
        VentasOutputPort puerto = mock(VentasOutputPort.class);
        when(puerto.precioPorPresentacion(8L, "CAJA")).thenReturn(Optional.empty());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> new VentasUseCase(puerto).registrarVenta(
                        venta(DetalleVenta.builder()
                                .loteId(8L)
                                .productoNombre("Medicamento")
                                .cantidad(1)
                                .precioUnitario(BigDecimal.ZERO)
                                .presentacionVenta("CAJA")
                                .unidadesPorPresentacion(20)
                                .build()),
                        PROPIETARIO));

        assertEquals("El lote no tiene un precio configurado para la presentación CAJA.", error.getMessage());
    }

    private Venta venta(DetalleVenta detalle) {
        return Venta.builder()
                .sucursal(Sucursal.builder().id(1L).build())
                .cliente(Cliente.builder()
                        .tipoDocumento("DNI")
                        .numeroDocumento("70000001")
                        .nombreCompleto("Cliente")
                        .build())
                .comprobante(Comprobante.builder()
                        .tipoComprobante("BOLETA")
                        .serieNumero("B001-1")
                        .build())
                .detalles(List.of(detalle))
                .tipoVenta("SIN_RECETA")
                .metodoPago("EFECTIVO")
                .build();
    }
}
