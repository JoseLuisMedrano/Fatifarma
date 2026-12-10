import React, { useEffect, useState } from 'react';
import axios from 'axios';
import { normalizarFechaVenta } from '../services/fechaVenta';
import { esCarnetExtranjeriaValido, esDniValido, esRucValido } from '../services/validacionesDocumentos';
import { descargarComprobantePdf, type VentaComprobantePdf } from '../services/comprobantePdf';

type PresentacionVenta = 'UNIDAD' | 'BLISTER' | 'CAJA';
type TipoVenta = 'SIN_RECETA' | 'CON_RECETA';
type TipoComprobante = 'BOLETA' | 'FACTURA';

interface ProductoVenta {
  id?: number;
  nombre: string;
  unidadStock?: string;
  unidadesPorBlister?: number;
  unidadesPorCaja?: number;
  fiscalizado?: boolean;
}

interface SucursalVenta { id: number; nombreSucursal: string; }

interface LoteVenta {
  id?: number;
  producto?: { id?: number };
  sucursal?: { id?: number };
  codigoLote?: string;
  cantidad?: number;
  precioVenta?: number;
  precioBlister?: number;
  precioCaja?: number;
  fechaVencimiento?: string;
}

interface ItemCarrito {
  key: string;
  loteId: number;
  productoId: number;
  sucursalId: number;
  productoNombre: string;
  presentacionVenta: PresentacionVenta;
  cantidad: number;
  unidadesPorPresentacion: number;
  precioUnitario: number;
  unidadBase: string;
  codigoLote: string;
}

interface VentaRegistrada extends VentaComprobantePdf {
  detalles?: Array<{
    cantidad?: number;
    unidadesPorPresentacion?: number;
    precioUnitario?: number;
    productoNombre?: string;
    presentacionVenta?: string;
  }>;
}

interface VentaModuleProps {
  usuarioId: number;
  usuarioNombre: string;
  productos: ProductoVenta[];
  sucursales: SucursalVenta[];
  stockTotal: number;
  lotes: number;
  lotesPorVencer: number;
  alertasStock: number;
  onVentaRegistrada: () => Promise<void>;
  onVerHistorial?: () => void;
}

const headers = () => ({});
const fechaLocal = () => {
  const hoy = new Date();
  return `${hoy.getFullYear()}-${String(hoy.getMonth() + 1).padStart(2, '0')}-${String(hoy.getDate()).padStart(2, '0')}`;
};
const soles = (monto: number) => new Intl.NumberFormat('es-PE', { style: 'currency', currency: 'PEN' }).format(monto);
const factorDe = (producto: ProductoVenta, presentacion: PresentacionVenta) => {
  if (presentacion === 'BLISTER') return producto.unidadesPorBlister || 0;
  if (presentacion === 'CAJA') return producto.unidadesPorCaja || 0;
  return 1;
};
const precioDe = (lote: LoteVenta, presentacion: PresentacionVenta) => {
  if (presentacion === 'BLISTER') return lote.precioBlister;
  if (presentacion === 'CAJA') return lote.precioCaja;
  return lote.precioVenta;
};

const VentaModule: React.FC<VentaModuleProps> = ({
  usuarioId,
  usuarioNombre,
  productos,
  sucursales,
  stockTotal,
  lotes,
  lotesPorVencer,
  alertasStock,
  onVentaRegistrada,
  onVerHistorial
}) => {
  const [sucursalId, setSucursalId] = useState('');
  const [productoId, setProductoId] = useState('');
  const [loteId, setLoteId] = useState('');
  const [lotesSucursal, setLotesSucursal] = useState<LoteVenta[]>([]);
  const [presentacion, setPresentacion] = useState<PresentacionVenta>('UNIDAD');
  const [cantidad, setCantidad] = useState('1');
  const [precioUnitario, setPrecioUnitario] = useState('');
  const [tipoVenta, setTipoVenta] = useState<TipoVenta>('SIN_RECETA');
  const [metodoPago, setMetodoPago] = useState('EFECTIVO');
  const [tipoComprobante, setTipoComprobante] = useState<TipoComprobante>('BOLETA');
  const [cliente, setCliente] = useState({ tipoDocumento: 'DNI', numeroDocumento: '', nombreCompleto: '' });
  const [datosFactura, setDatosFactura] = useState({ ruc: '', razonSocial: '' });
  const [receta, setReceta] = useState({ numero: '', medico: '', tipoColegiatura: 'CMP', colegiatura: '', rne: '', fechaEmision: fechaLocal(), fechaVigencia: '', archivo: null as File | null });
  const [carrito, setCarrito] = useState<ItemCarrito[]>([]);
  const [ventas, setVentas] = useState<VentaRegistrada[]>([]);
  const [ventaComprobante, setVentaComprobante] = useState<VentaRegistrada | null>(null);
  const [cargandoLotes, setCargandoLotes] = useState(false);
  const [guardando, setGuardando] = useState(false);
  const [mensaje, setMensaje] = useState('');
  const [error, setError] = useState('');

  const cargarResumenDia = async () => {
    try {
      const response = await axios.get<VentaRegistrada[]>('/api/v1/ventas', { headers: headers(), withCredentials: true });
      setVentas(response.data || []);
    } catch {
      setVentas([]);
    }
  };

  useEffect(() => {
    let activo = true;
    queueMicrotask(() => { if (activo) void cargarResumenDia(); });
    return () => { activo = false; };
  }, []);

  const cargarLotesSucursal = async (id: string) => {
    setSucursalId(id);
    setLoteId('');
    setProductoId('');
    setLotesSucursal([]);
    setError('');
    if (!id) return;
    setCargandoLotes(true);
    try {
      const response = await axios.get<LoteVenta[]>(`/api/v1/inventario/lotes/${id}`, { headers: headers(), withCredentials: true });
      setLotesSucursal(response.data || []);
    } catch {
      setError('No se pudieron consultar los lotes de la sucursal seleccionada.');
    } finally {
      setCargandoLotes(false);
    }
  };

  const productoSeleccionado = productos.find((producto) => String(producto.id) === productoId);
  const lotesDisponibles = lotesSucursal.filter((lote) =>
    String(lote.producto?.id) === productoId && (lote.cantidad || 0) > 0 && (lote.fechaVencimiento || '') >= fechaLocal()
  );
  const loteSeleccionado = lotesDisponibles.find((lote) => String(lote.id) === loteId);
  const factorPresentacion = productoSeleccionado ? factorDe(productoSeleccionado, presentacion) : 0;
  const unidadesBaseNecesarias = Number(cantidad || 0) * factorPresentacion;
  const reservadoEnCarrito = carrito.filter((item) => item.loteId === Number(loteId))
    .reduce((total, item) => total + item.cantidad * item.unidadesPorPresentacion, 0);
  const hayStockParaLinea = Boolean(loteSeleccionado) && unidadesBaseNecesarias + reservadoEnCarrito <= (loteSeleccionado?.cantidad || 0);
  const totalCarrito = carrito.reduce((total, item) => total + item.cantidad * item.precioUnitario, 0);

  const seleccionarPresentacion = (seleccion: PresentacionVenta) => {
    setPresentacion(seleccion);
    const precio = loteSeleccionado ? precioDe(loteSeleccionado, seleccion) : undefined;
    setPrecioUnitario(precio == null ? '' : String(precio));
  };

  const agregarAlCarrito = () => {
    setError('');
    setMensaje('');
    if (!productoSeleccionado || !loteSeleccionado || !sucursalId) {
      setError('Selecciona farmacia, medicamento y lote disponibles.');
      return;
    }
    if (factorPresentacion <= 0) {
      setError(`Configura las unidades por ${presentacion === 'BLISTER' ? 'blíster' : 'caja'} en el catálogo del medicamento.`);
      return;
    }
    if (!Number.isInteger(Number(cantidad)) || Number(cantidad) <= 0 || !precioUnitario.trim() || Number(precioUnitario) < 0) {
      setError('Ingresa una cantidad entera y un precio válido.');
      return;
    }
    if (!hayStockParaLinea) {
      setError(`El lote ${loteSeleccionado.codigoLote || ''} no tiene unidades suficientes para esta presentación.`);
      return;
    }
    setCarrito((actual) => [...actual, {
      key: `${Date.now()}-${Math.random()}`,
      loteId: Number(loteSeleccionado.id),
      productoId: Number(productoSeleccionado.id),
      sucursalId: Number(sucursalId),
      productoNombre: productoSeleccionado.nombre,
      presentacionVenta: presentacion,
      cantidad: Number(cantidad),
      unidadesPorPresentacion: factorPresentacion,
      precioUnitario: Number(precioUnitario),
      unidadBase: productoSeleccionado.unidadStock || 'unidades',
      codigoLote: loteSeleccionado.codigoLote || ''
    }]);
    setMensaje(`${productoSeleccionado.nombre} agregado al carrito.`);
  };

  const registrarVenta = async (event: React.FormEvent) => {
    event.preventDefault();
    setError('');
    setMensaje('');
    if (!usuarioId) {
      setError('La sesión no incluye el ID del usuario. Cierra sesión e ingresa nuevamente.');
      return;
    }
    const numeroDocumento = cliente.numeroDocumento.trim();
    if (cliente.tipoDocumento === 'DNI' && !esDniValido(numeroDocumento)) {
      setError('El DNI debe contener exactamente 8 dígitos.');
      return;
    }
    if (cliente.tipoDocumento === 'RUC' && !esRucValido(numeroDocumento)) {
      setError('El RUC no es válido; revisa sus 11 dígitos.');
      return;
    }
    if (cliente.tipoDocumento === 'CE' && !esCarnetExtranjeriaValido(numeroDocumento)) {
      setError('El carné de extranjería debe tener entre 9 y 12 caracteres alfanuméricos.');
      return;
    }
    if (tipoComprobante === 'FACTURA' && !esRucValido(datosFactura.ruc.trim())) {
      setError('Ingresa un RUC válido para la factura.');
      return;
    }
    if (carrito.length === 0) {
      setError('Agrega al menos un producto al carrito.');
      return;
    }
    if (tipoVenta === 'CON_RECETA' && (!receta.numero.trim() || !receta.medico.trim() || !receta.colegiatura.trim() || !receta.fechaEmision)) {
      setError('Completa los datos obligatorios de la receta médica.');
      return;
    }

    const clientePayload = {
      tipoDocumento: cliente.tipoDocumento,
      numeroDocumento: cliente.numeroDocumento.trim(),
      nombreCompleto: cliente.nombreCompleto.trim()
    };
    const ventaPayload = {
      usuario: { id: usuarioId },
      sucursal: { id: Number(sucursalId) },
      cliente: clientePayload,
      receta: tipoVenta === 'CON_RECETA' ? {
        cliente: clientePayload,
        recetaNumero: receta.numero.trim(),
        medicoNombre: receta.medico.trim(),
        tipoColegiatura: receta.tipoColegiatura,
        medicoColegiatura: receta.colegiatura.trim(),
        medicoRne: receta.rne.trim() || null,
        fechaEmision: receta.fechaEmision,
        fechaVigencia: receta.fechaVigencia || null
      } : null,
      comprobante: {
        tipoComprobante,
        serieNumero: `${tipoComprobante === 'BOLETA' ? 'B001' : 'F001'}-${Date.now()}`,
        rucFactura: tipoComprobante === 'FACTURA' ? datosFactura.ruc.trim() : null,
        razonSocialFactura: tipoComprobante === 'FACTURA' ? datosFactura.razonSocial.trim() : null
      },
      detalles: carrito.map((item) => ({
        loteId: item.loteId,
        productoNombre: item.productoNombre,
        cantidad: item.cantidad,
        precioUnitario: item.precioUnitario,
        presentacionVenta: item.presentacionVenta,
        unidadesPorPresentacion: item.unidadesPorPresentacion
      })),
      tipoVenta,
      metodoPago
    };

    const formData = new FormData();
    formData.append('venta', JSON.stringify(ventaPayload));
    if (tipoVenta === 'CON_RECETA' && receta.archivo) {
      formData.append('recetaArchivo', receta.archivo);
    }

    setVentaComprobante(null);
    setGuardando(true);
    try {
      const response = await axios.post<VentaRegistrada>('/api/v1/ventas', formData, { headers: headers(), withCredentials: true });
      setVentaComprobante(response.data);
      setMensaje(`Venta ${response.data?.id ? `#${response.data.id} ` : ''}registrada. Ya puedes descargar el comprobante.`);
      setCarrito([]);
      await cargarLotesSucursal(sucursalId);
      await cargarResumenDia();
      await onVentaRegistrada();
    } catch (submitError: any) {
      console.error('Full error:', submitError);
      console.error('Error response:', submitError.response?.data);
      console.error('Error status:', submitError.response?.status);
      console.error('Error headers:', submitError.response?.headers);
      setError(submitError.response?.data?.message || JSON.stringify(submitError.response?.data) || 'No se pudo registrar la venta. Verifica stock, lote y datos del comprobante.');
    } finally {
      setGuardando(false);
    }
  };

  const descargarComprobante = async () => {
    if (!ventaComprobante) return;
    setError('');
    try {
      await descargarComprobantePdf(ventaComprobante);
    } catch (error) {
      console.error('No se pudo generar el PDF del comprobante.', error);
      setError('La venta se guardó, pero no se pudo generar el PDF. Intenta descargarlo desde el historial.');
    }
  };

  const ventasDeHoy = ventas.filter((venta) => normalizarFechaVenta(venta.fechaVenta).slice(0, 10) === fechaLocal());
  const totalVendidoHoy = ventasDeHoy.reduce((total, venta) => total + Number(venta.total ?? venta.Total ?? 0), 0);
  const unidadesVendidasHoy = ventasDeHoy.reduce((total, venta) => total + (venta.detalles || []).reduce((subtotal, detalle) => subtotal + (detalle.cantidad || 0) * (detalle.unidadesPorPresentacion || 1), 0), 0);
  const efectivoHoy = ventasDeHoy.filter((venta) => venta.metodoPago?.toUpperCase() === 'EFECTIVO').reduce((total, venta) => total + Number(venta.total ?? venta.Total ?? 0), 0);
  const pagosDigitalesHoy = totalVendidoHoy - efectivoHoy;
  const ventasHora = Array.from({ length: 8 }, (_, index) => {
    const hora = index * 2 + 6;
    const total = ventasDeHoy.filter((venta) => {
      const horaVenta = Number(normalizarFechaVenta(venta.fechaVenta).slice(11, 13));
      return horaVenta >= hora && horaVenta < hora + 2;
    })
      .reduce((sum, venta) => sum + Number(venta.total ?? venta.Total ?? 0), 0);
    return { hora: `${hora.toString().padStart(2, '0')}h`, total };
  });

  return (
    <div className="sales-dashboard">
      <div className="sales-kpi-grid">
        <article className="sales-kpi sales-kpi-stock"><span>▦</span><div><small>Stock total</small><strong>{stockTotal.toLocaleString('es-PE')}</strong><em>unidades base</em></div></article>
        <article className="sales-kpi sales-kpi-lots"><span>▣</span><div><small>Productos por lote</small><strong>{lotes}</strong><em>lotes activos</em></div></article>
        <article className="sales-kpi sales-kpi-expiry"><span>◷</span><div><small>Próximos a vencer</small><strong>{lotesPorVencer}</strong><em>en 30 días</em></div></article>
        <article className="sales-kpi sales-kpi-low"><span>!</span><div><small>Stock mínimo</small><strong>{alertasStock}</strong><em>productos críticos</em></div></article>
      </div>

      <div className="sales-workspace-grid">
        <div className="sales-entry-column">
          <form className="dashboard-panel sale-form-panel" onSubmit={registrarVenta}>
            <div className="panel-heading"><div><span className="panel-kicker">Caja</span><h2>Registro de venta</h2></div><div className="sale-heading-actions">{onVerHistorial && <button className="sale-historial-button" type="button" onClick={onVerHistorial}>🧾 Ver historial de ventas</button>}<span className="sale-user-label">{usuarioNombre}</span></div></div>
            {productoSeleccionado?.fiscalizado && (
              <div className="sale-fiscalizado-alert" role="alert">
                <span className="alert-icon">⚠</span>
                <span className="alert-text">Producto fiscalizado: Esta venta requiere receta médica (tipo de venta "Con receta")</span>
              </div>
            )}
            <div className="sale-form-grid">
              <label>Farmacia<select required value={sucursalId} disabled={carrito.length > 0} onChange={(event) => void cargarLotesSucursal(event.target.value)}><option value="">Selecciona una sucursal</option>{sucursales.map((sucursal) => <option key={sucursal.id} value={sucursal.id}>{sucursal.nombreSucursal}</option>)}</select></label>
              <label>Producto<select required value={productoId} disabled={!sucursalId} onChange={(event) => { setProductoId(event.target.value); setLoteId(''); setPresentacion('UNIDAD'); setPrecioUnitario(''); }}><option value="">Selecciona un producto</option>{productos.map((producto) => <option key={producto.id} value={producto.id}>{producto.nombre}</option>)}</select></label>
              <label>Lote disponible<select required value={loteId} disabled={!productoId || cargandoLotes} onChange={(event) => { const lote = lotesDisponibles.find((item) => String(item.id) === event.target.value); setLoteId(event.target.value); const precio = lote ? precioDe(lote, presentacion) : undefined; setPrecioUnitario(precio == null ? '' : String(precio)); }}><option value="">{cargandoLotes ? 'Cargando lotes…' : 'Selecciona lote'}</option>{lotesDisponibles.map((lote) => <option key={lote.id} value={lote.id}>{lote.codigoLote} · {lote.cantidad} {productoSeleccionado?.unidadStock || 'unidades'} · vence {lote.fechaVencimiento}</option>)}</select></label>
              <label>Presentación<select required value={presentacion} disabled={!productoId || !loteSeleccionado} onChange={(event) => seleccionarPresentacion(event.target.value as PresentacionVenta)}><option value="UNIDAD">Unidad · 1 {productoSeleccionado?.unidadStock || 'unidad'}{loteSeleccionado?.precioVenta != null ? ` · S/ ${Number(loteSeleccionado.precioVenta).toFixed(2)}` : ' · precio pendiente'}</option><option value="BLISTER" disabled={!productoSeleccionado?.unidadesPorBlister || loteSeleccionado?.precioBlister == null}>Blíster · {productoSeleccionado?.unidadesPorBlister || 'sin equivalencia'} {productoSeleccionado?.unidadStock || 'unidades'}{loteSeleccionado?.precioBlister != null ? ` · S/ ${Number(loteSeleccionado.precioBlister).toFixed(2)}` : ' · precio pendiente'}</option><option value="CAJA" disabled={!productoSeleccionado?.unidadesPorCaja || loteSeleccionado?.precioCaja == null}>Caja · {productoSeleccionado?.unidadesPorCaja || 'sin equivalencia'} {productoSeleccionado?.unidadStock || 'unidades'}{loteSeleccionado?.precioCaja != null ? ` · S/ ${Number(loteSeleccionado.precioCaja).toFixed(2)}` : ' · precio pendiente'}</option></select></label>
              <label>Cantidad<input required type="number" min="1" step="1" value={cantidad} onChange={(event) => setCantidad(event.target.value)} /></label>
              <label>Precio por presentación<input required readOnly type="number" min="0" step="0.01" value={precioUnitario} /></label>
              <label>Total de línea<input readOnly value={soles(Number(cantidad || 0) * Number(precioUnitario || 0))} /></label>
              <label>Método de pago<select required value={metodoPago} onChange={(event) => setMetodoPago(event.target.value)}><option value="EFECTIVO">Efectivo</option><option value="YAPE">Yape</option><option value="TARJETA">Tarjeta</option><option value="TRANSFERENCIA">Transferencia</option></select></label>
              <label>Tipo de venta<select required value={tipoVenta} onChange={(event) => setTipoVenta(event.target.value as TipoVenta)}><option value="SIN_RECETA">Venta libre</option><option value="CON_RECETA">Con receta</option></select></label>
            </div>
            {loteSeleccionado && <p className={`sale-stock-note ${hayStockParaLinea ? '' : 'is-insufficient'}`}>Disponible: {loteSeleccionado.cantidad} {productoSeleccionado?.unidadStock || 'unidades'} base · se descontarán {unidadesBaseNecesarias}.</p>}
            <div className="sale-customer-grid">
              <label>Tipo de documento<select required value={cliente.tipoDocumento} onChange={(event) => setCliente({ ...cliente, tipoDocumento: event.target.value })}><option value="DNI">DNI</option><option value="CE">Carné de extranjería</option><option value="RUC">RUC</option></select></label>
              <label>Número de documento<input required inputMode={cliente.tipoDocumento === 'CE' ? 'text' : 'numeric'} maxLength={cliente.tipoDocumento === 'DNI' ? 8 : cliente.tipoDocumento === 'RUC' ? 11 : 12} pattern={cliente.tipoDocumento === 'DNI' ? '[0-9]{8}' : cliente.tipoDocumento === 'RUC' ? '(10|15|17|20)[0-9]{9}' : '[A-Za-z0-9]{9,12}'} value={cliente.numeroDocumento} onChange={(event) => setCliente({ ...cliente, numeroDocumento: cliente.tipoDocumento === 'CE' ? event.target.value.toUpperCase() : event.target.value.replace(/[^0-9]/g, '') })} /></label>
              <label className="sale-customer-name">Nombre completo<input required value={cliente.nombreCompleto} onChange={(event) => setCliente({ ...cliente, nombreCompleto: event.target.value })} /></label>
              <label>Comprobante<select required value={tipoComprobante} onChange={(event) => setTipoComprobante(event.target.value as TipoComprobante)}><option value="BOLETA">Boleta</option><option value="FACTURA">Factura</option></select></label>
              {tipoComprobante === 'FACTURA' && <><label>RUC de factura<input required inputMode="numeric" maxLength={11} pattern="(10|15|17|20)[0-9]{9}" value={datosFactura.ruc} onChange={(event) => setDatosFactura({ ...datosFactura, ruc: event.target.value.replace(/[^0-9]/g, '') })} /></label><label>Razón social<input required value={datosFactura.razonSocial} onChange={(event) => setDatosFactura({ ...datosFactura, razonSocial: event.target.value })} /></label></>}
            </div>
            {tipoVenta === 'CON_RECETA' && <div className="sale-prescription-grid"><div className="sale-section-label"><span className="panel-kicker">Control regulatorio</span><strong>Datos de receta médica</strong></div><label>Número de receta<input required value={receta.numero} onChange={(event) => setReceta({ ...receta, numero: event.target.value })} /></label><label>Médico<input required value={receta.medico} onChange={(event) => setReceta({ ...receta, medico: event.target.value })} /></label><label>Colegiatura<select value={receta.tipoColegiatura} onChange={(event) => setReceta({ ...receta, tipoColegiatura: event.target.value })}><option value="CMP">CMP</option><option value="COP">COP</option></select></label><label>Número de colegiatura<input required value={receta.colegiatura} onChange={(event) => setReceta({ ...receta, colegiatura: event.target.value })} /></label><label>RNE<input value={receta.rne} onChange={(event) => setReceta({ ...receta, rne: event.target.value })} /></label><label>Emisión<input required type="date" value={receta.fechaEmision} onChange={(event) => setReceta({ ...receta, fechaEmision: event.target.value })} /></label><label>Vigencia<input type="date" value={receta.fechaVigencia} onChange={(event) => setReceta({ ...receta, fechaVigencia: event.target.value })} /></label><label>Adjuntar receta<input type="file" accept=".pdf,.jpg,.jpeg,.png" onChange={(event) => setReceta({ ...receta, archivo: event.target.files?.[0] || null })} />{receta.archivo && <span className="file-name">{receta.archivo.name}</span>}</label></div>}
            {error && <div className="sale-feedback sale-feedback-error" role="alert">{error}</div>}
            {mensaje && <div className="sale-feedback sale-feedback-success" role="status">{mensaje}</div>}
            {ventaComprobante && <button className="sale-submit-button sale-download-button" type="button" onClick={() => void descargarComprobante()}>Descargar {ventaComprobante.comprobante?.tipoComprobante?.toLowerCase() || 'comprobante'} PDF</button>}
            <div className="sale-form-actions"><button className="sale-add-button" type="button" disabled={!hayStockParaLinea} onClick={agregarAlCarrito}>Agregar al carrito</button><span>Total carrito <strong>{soles(totalCarrito)}</strong></span><button className="sale-submit-button" type="submit" disabled={guardando || carrito.length === 0}>{guardando ? 'Registrando…' : `Generar ${tipoComprobante === 'BOLETA' ? 'boleta' : 'factura'}`}</button></div>
          </form>

          <section className="dashboard-panel sale-cart-panel">
            <div className="panel-heading"><div><span className="panel-kicker">Detalle</span><h2>Carrito de compras</h2></div><span className="inventory-count">{carrito.length} productos</span></div>
            {carrito.length === 0 ? <p className="panel-empty">Agrega productos desde el formulario para iniciar la venta.</p> : <div className="table-scroll"><table className="sale-cart-table"><thead><tr><th>Producto</th><th>Lote</th><th>Presentación</th><th>Cantidad</th><th>Subtotal</th><th></th></tr></thead><tbody>{carrito.map((item) => <tr key={item.key}><td><strong>{item.productoNombre}</strong></td><td>{item.codigoLote}</td><td>{item.presentacionVenta}</td><td>{item.cantidad}</td><td>{soles(item.cantidad * item.precioUnitario)}</td><td><button className="sale-remove-button" type="button" aria-label={`Quitar ${item.productoNombre}`} onClick={() => setCarrito((actual) => actual.filter((linea) => linea.key !== item.key))}>×</button></td></tr>)}</tbody></table></div>}
          </section>
        </div>

        <aside className="sales-side-column">
          <section className="dashboard-panel sale-day-summary"><div className="panel-heading"><div><span className="panel-kicker">Hoy</span><h2>Resumen del día</h2></div></div><div className="sale-day-kpis"><div><span>Ventas totales</span><strong>{soles(ventasDeHoy.reduce((total, venta) => total + Number(venta.total ?? venta.Total ?? 0), 0))}</strong></div><div><span>Unidades vendidas</span><strong>{unidadesVendidasHoy.toLocaleString('es-PE')}</strong></div><div><span>Efectivo</span><strong>{soles(efectivoHoy)}</strong></div><div><span>Pagos digitales</span><strong>{soles(pagosDigitalesHoy)}</strong></div></div></section>
          <section className="dashboard-panel sale-day-chart-panel"><div className="panel-heading"><div><span className="panel-kicker">Actividad</span><h2>Ventas del día</h2></div><span className="inventory-count">Por hora</span></div>{ventasDeHoy.length === 0 ? <p className="panel-empty">Aún no hay ventas registradas hoy.</p> : <div className="sale-hour-chart" aria-label="Ventas por hora">{ventasHora.map((item) => { const maximo = Math.max(...ventasHora.map((hora) => hora.total), 1); return <div className="sale-hour-column" key={item.hora}><strong>{item.total > 0 ? soles(item.total) : ''}</strong><span style={{ height: `${Math.max(item.total / maximo * 100, item.total > 0 ? 5 : 0)}%` }} /><small>{item.hora}</small></div>; })}</div>}</section>
        </aside>
      </div>
    </div>
  );
};

export default VentaModule;