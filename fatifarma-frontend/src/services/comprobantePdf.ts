import { normalizarFechaVenta } from './fechaVenta';

export interface VentaComprobantePdf {
  id?: number;
  fechaVenta?: string | number[];
  total?: number;
  Total?: number;
  metodoPago?: string;
  sucursal?: { nombreSucursal?: string };
  cliente?: { tipoDocumento?: string; numeroDocumento?: string; nombreCompleto?: string };
  comprobante?: {
    tipoComprobante?: string;
    serieNumero?: string;
    rucFactura?: string;
    razonSocialFactura?: string;
  };
  detalles?: Array<{
    productoNombre?: string;
    cantidad?: number;
    precioUnitario?: number;
    presentacionVenta?: string;
  }>;
}

const soles = (monto: number) => new Intl.NumberFormat('es-PE', {
  style: 'currency',
  currency: 'PEN'
}).format(monto);

export const descargarComprobantePdf = async (venta: VentaComprobantePdf) => {
  const tipo = venta.comprobante?.tipoComprobante?.toUpperCase();
  if (tipo !== 'BOLETA' && tipo !== 'FACTURA') {
    throw new Error('La venta no tiene un tipo de comprobante válido.');
  }

  const [{ jsPDF }, { default: autoTable }] = await Promise.all([
    import('jspdf'),
    import('jspdf-autotable')
  ]);
  const documento = new jsPDF({ orientation: 'portrait', unit: 'mm', format: 'a4' });
  const ancho = documento.internal.pageSize.getWidth();
  const alto = documento.internal.pageSize.getHeight();
  const margen = 16;
  const serie = venta.comprobante?.serieNumero || `VENTA-${venta.id ?? 'SIN-ID'}`;
  const detalles = venta.detalles || [];
  const totalCalculado = detalles.reduce(
    (suma, detalle) => suma + Number(detalle.cantidad || 0) * Number(detalle.precioUnitario || 0),
    0
  );
  const total = Number(venta.total ?? venta.Total ?? totalCalculado);
  const fecha = normalizarFechaVenta(venta.fechaVenta).replace('T', ' ').slice(0, 19) || 'No disponible';

  documento.setFont('helvetica', 'bold');
  documento.setFontSize(20);
  documento.text('FATIFARMA', margen, 20);
  documento.setFontSize(14);
  documento.text(tipo === 'BOLETA' ? 'BOLETA DE VENTA' : 'FACTURA', ancho - margen, 20, { align: 'right' });

  documento.setFont('helvetica', 'normal');
  documento.setFontSize(10);
  documento.text(`Serie y número: ${serie}`, margen, 31);
  documento.text(`Venta: ${venta.id != null ? `#${venta.id}` : '—'}`, margen, 38);
  documento.text(`Fecha de emisión: ${fecha}`, margen, 45);
  documento.text(`Sucursal: ${venta.sucursal?.nombreSucursal || '—'}`, margen, 52);

  documento.setFont('helvetica', 'bold');
  documento.text('DATOS DEL CLIENTE', margen, 64);
  documento.setFont('helvetica', 'normal');
  documento.text(`Nombre: ${venta.cliente?.nombreCompleto || '—'}`, margen, 71);
  documento.text(
    `Documento: ${venta.cliente?.tipoDocumento || '—'} ${venta.cliente?.numeroDocumento || '—'}`,
    margen,
    78
  );
  if (tipo === 'FACTURA') {
    documento.text(`RUC: ${venta.comprobante?.rucFactura || '—'}`, margen, 85);
    documento.text(`Razón social: ${venta.comprobante?.razonSocialFactura || '—'}`, margen, 92);
  }

  const inicioTabla = tipo === 'FACTURA' ? 100 : 86;
  autoTable(documento, {
    startY: inicioTabla,
    margin: { left: margen, right: margen, bottom: 20 },
    head: [['Producto', 'Presentación', 'Cant.', 'P. unitario', 'Importe']],
    body: detalles.map((detalle) => {
      const cantidad = Number(detalle.cantidad || 0);
      const precio = Number(detalle.precioUnitario || 0);
      return [
        detalle.productoNombre || 'Producto',
        detalle.presentacionVenta || '—',
        String(cantidad),
        soles(precio),
        soles(cantidad * precio)
      ];
    }),
    foot: [['', '', '', 'TOTAL', soles(total)]],
    showFoot: 'lastPage',
    styles: { font: 'helvetica', fontSize: 8, cellPadding: 3 },
    headStyles: { fillColor: [22, 88, 125] },
    footStyles: { fillColor: [235, 243, 247], textColor: [23, 56, 77], fontStyle: 'bold' },
    columnStyles: {
      0: { cellWidth: 'auto' },
      1: { cellWidth: 29 },
      2: { cellWidth: 16, halign: 'right' },
      3: { cellWidth: 31, halign: 'right' },
      4: { cellWidth: 31, halign: 'right' }
    }
  });

  const finalY = (documento as typeof documento & { lastAutoTable?: { finalY: number } }).lastAutoTable?.finalY
    ?? inicioTabla;
  const yPago = Math.min(finalY + 9, alto - 24);
  documento.setFontSize(9);
  documento.text(`Método de pago: ${venta.metodoPago || '—'}`, margen, yPago);
  documento.setFontSize(8);
  documento.text(
    'Representación interna de la venta. No es un comprobante electrónico autorizado por SUNAT.',
    margen,
    alto - 10,
    { maxWidth: ancho - margen * 2 }
  );

  const nombreArchivo = `${tipo.toLowerCase()}-${serie.replace(/[^A-Za-z0-9_-]/g, '-')}.pdf`;
  documento.save(nombreArchivo);
};
