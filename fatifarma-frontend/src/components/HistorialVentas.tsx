import React, { useEffect, useRef, useState } from 'react';
import axios from 'axios';
import { normalizarFechaVenta } from '../services/fechaVenta';
import { descargarComprobantePdf, type VentaComprobantePdf } from '../services/comprobantePdf';

interface DetalleVentaHistorial {
  cantidad?: number;
  precioUnitario?: number;
  productoNombre?: string;
  presentacionVenta?: string;
  unidadesPorPresentacion?: number;
}

interface RecetaHistorial {
  id?: number;
  recetaNumero?: string;
  medicoNombre?: string;
  medicoColegiatura?: string;
  fechaEmision?: string;
  recetaFotocopiadaBase64?: string | null;
}

interface ComprobanteHistorial {
  tipoComprobante?: string;
  serieNumero?: string;
  rucFactura?: string;
  razonSocialFactura?: string;
}

interface VentaHistorial extends VentaComprobantePdf {
  tipoVenta?: string;
  usuario?: { id?: number; rol?: { nombrerol?: string }; nombre?: string; email?: string };
  receta?: RecetaHistorial | null;
  comprobante?: ComprobanteHistorial;
  detalles?: DetalleVentaHistorial[];
}

const headers = () => ({});
const soles = (monto: number) => new Intl.NumberFormat('es-PE', { style: 'currency', currency: 'PEN' }).format(monto);

/** Detecta el tipo de archivo desde los bytes magicos del base64. */
const tipoMimeDesdeBase64 = (base64?: string | null): string | null => {
  if (!base64) return null;
  if (base64.startsWith('/9j/')) return 'image/jpeg';
  if (base64.startsWith('iVBORw0KGgo')) return 'image/png';
  if (base64.startsWith('R0lGOD')) return 'image/gif';
  if (base64.startsWith('Qk')) return 'image/bmp';
  if (base64.startsWith('JVBERi')) return 'application/pdf';
  return null;
};

type FiltroTipo = 'TODAS' | 'CON_RECETA' | 'SIN_RECETA';

const HistorialVentas: React.FC = () => {
  const [ventas, setVentas] = useState<VentaHistorial[]>([]);
  const [filtro, setFiltro] = useState<FiltroTipo>('TODAS');
  const [cargando, setCargando] = useState(false);
  const [error, setError] = useState('');
  const [mensaje, setMensaje] = useState('');
  const [adjuntandoId, setAdjuntandoId] = useState<number | null>(null);
  const [descargandoId, setDescargandoId] = useState<number | null>(null);
  const [vistaPrevia, setVistaPrevia] = useState<string | null>(null);
  const archivoInputRef = useRef<HTMLInputElement>(null);

  const cargarVentas = async () => {
    setCargando(true);
    setError('');
    try {
      const response = await axios.get<VentaHistorial[]>('/api/v1/ventas', { headers: headers(), withCredentials: true });
      setVentas(response.data || []);
    } catch {
      setError('No se pudieron cargar las ventas.');
      setVentas([]);
    } finally {
      setCargando(false);
    }
  };

  useEffect(() => {
    void cargarVentas();
  }, []);

  const adjuntarCopia = async (ventaId: number, archivo: File) => {
    setError('');
    setMensaje('');
    try {
      const formData = new FormData();
      formData.append('archivo', archivo);
      await axios.put(`/api/v1/ventas/${ventaId}/receta/copia`, formData, { withCredentials: true });
      setMensaje(`Copia de receta adjunta a la venta #${ventaId}.`);
      await cargarVentas();
    } catch (err: any) {
      const detalle = err.response?.data?.error || 'No se pudo adjuntar la copia de la receta.';
      setError(detalle);
    }
  };

  const solicitarArchivo = (ventaId: number) => {
    setAdjuntandoId(ventaId);
    archivoInputRef.current?.click();
  };

  const manejarArchivo = (e: React.ChangeEvent<HTMLInputElement>) => {
    const archivo = e.target.files?.[0];
    const ventaId = adjuntandoId;
    setAdjuntandoId(null);
    e.target.value = '';
    if (archivo && ventaId != null) {
      void adjuntarCopia(ventaId, archivo);
    }
  };

  const abrirVista = (base64?: string | null) => {
    if (base64) {
      setVistaPrevia(base64);
    }
  };

  const descargarComprobante = async (venta: VentaHistorial) => {
    if (!venta.comprobante?.tipoComprobante) {
      setError('Esta venta no tiene un comprobante disponible para descargar.');
      return;
    }
    setError('');
    setMensaje('');
    setDescargandoId(venta.id ?? null);
    try {
      await descargarComprobantePdf(venta);
      setMensaje(`Se descargó el comprobante ${venta.comprobante.serieNumero || ''}.`);
    } catch (downloadError) {
      console.error('No se pudo generar el PDF del comprobante.', downloadError);
      setError('No se pudo generar el PDF del comprobante.');
    } finally {
      setDescargandoId(null);
    }
  };

  const cerrarVista = () => {
    setVistaPrevia(null);
  };

  const ventasFiltradas = ventas.filter((venta) => {
    if (filtro === 'CON_RECETA') return venta.tipoVenta === 'CON_RECETA';
    if (filtro === 'SIN_RECETA') return venta.tipoVenta === 'SIN_RECETA';
    return true;
  });

  const totalFiltrado = ventasFiltradas.reduce((total, venta) => total + Number(venta.total ?? venta.Total ?? 0), 0);
  const conReceta = ventasFiltradas.filter((venta) => venta.tipoVenta === 'CON_RECETA').length;
  const sinReceta = ventasFiltradas.filter((venta) => venta.tipoVenta === 'SIN_RECETA').length;

  return (
    <div className="historial-dashboard">
      <input ref={archivoInputRef} type="file" accept=".pdf,.jpg,.jpeg,.png" style={{ display: 'none' }} onChange={manejarArchivo} />

      <div className="historial-filtro-bar">
        <div className="historial-filtro-grupo" role="group" aria-label="Filtrar por tipo de venta">
          <button className={`historial-filtro-btn ${filtro === 'TODAS' ? 'selected' : ''}`} type="button" onClick={() => setFiltro('TODAS')}>Todas</button>
          <button className={`historial-filtro-btn ${filtro === 'CON_RECETA' ? 'selected' : ''}`} type="button" onClick={() => setFiltro('CON_RECETA')}>Con receta</button>
          <button className={`historial-filtro-btn ${filtro === 'SIN_RECETA' ? 'selected' : ''}`} type="button" onClick={() => setFiltro('SIN_RECETA')}>Venta libre</button>
        </div>
        <button className="historial-refresh-btn" type="button" onClick={() => void cargarVentas()}>↻ Actualizar</button>
      </div>

      <div className="historial-resumen-grid">
        <article className="historial-resumen-card historial-resumen-total">
          <small>Total filtrado</small>
          <strong>{soles(totalFiltrado)}</strong>
          <em>{ventasFiltradas.length} ventas</em>
        </article>
        <article className="historial-resumen-card historial-resumen-receta">
          <small>Con receta</small>
          <strong>{conReceta}</strong>
          <em>ventas fiscalizadas</em>
        </article>
        <article className="historial-resumen-card historial-resumen-libre">
          <small>Venta libre</small>
          <strong>{sinReceta}</strong>
          <em>sin receta</em>
        </article>
      </div>

      {error && <div className="historial-feedback-error" role="alert">{error}</div>}
      {mensaje && <div className="historial-feedback-ok" role="status">{mensaje}</div>}
      {cargando && <p className="historial-cargando">Cargando ventas…</p>}
      {!cargando && ventasFiltradas.length === 0 && <p className="historial-vacio">No hay ventas para mostrar.</p>}

      {!cargando && ventasFiltradas.length > 0 && (
        <div className="table-scroll">
          <table className="historial-tabla">
            <thead>
              <tr>
                <th>#</th>
                <th>Fecha</th>
                <th>Tipo</th>
                <th>Comprobante</th>
                <th>Sucursal</th>
                <th>Cliente</th>
                <th>Usuario</th>
                <th>Receta</th>
                <th>Productos</th>
                <th>Total</th>
                <th>Pago</th>
                <th>Acciones</th>
              </tr>
            </thead>
            <tbody>
              {ventasFiltradas.map((venta) => (
                <tr key={venta.id}>
                  <td><strong>{venta.id}</strong></td>
                  <td>{normalizarFechaVenta(venta.fechaVenta).slice(0, 16).replace('T', ' ') || '—'}</td>
                  <td>
                    <span className={`historial-tipo-pill ${venta.tipoVenta === 'CON_RECETA' ? 'es-receta' : 'es-libre'}`}>
                      {venta.tipoVenta === 'CON_RECETA' ? 'Con receta' : 'Libre'}
                    </span>
                  </td>
                  <td>{venta.comprobante?.tipoComprobante || '—'}</td>
                  <td>{venta.sucursal?.nombreSucursal || '—'}</td>
                  <td>{venta.cliente?.nombreCompleto || '—'}</td>
                  <td>
                    <span className="historial-rol-pill">
                      {venta.usuario?.rol?.nombrerol || '—'}
                    </span>
                  </td>
                  <td>
                    {venta.receta ? (
                      <div className="historial-receta-celda">
                        <span>{venta.receta.recetaNumero || '—'} · {venta.receta.medicoNombre || '—'}</span>
                        <span className="historial-copia-estado">
                          {venta.receta.recetaFotocopiadaBase64 ? 'Copia adjunta' : 'Sin copia'}
                        </span>
                        <button
                          className="historial-adjuntar-btn"
                          type="button"
                          disabled={adjuntandoId === venta.id}
                          onClick={() => solicitarArchivo(venta.id!)}
                        >
                          {adjuntandoId === venta.id ? 'Subiendo…' : 'Adjuntar copia'}
                        </button>
                      </div>
                    ) : '—'}
                  </td>
                  <td>
                    <ul className="historial-detalle-lista">
                      {(venta.detalles || []).map((detalle, index) => (
                        <li key={index}>{detalle.productoNombre || '—'} · {detalle.cantidad || 0} {detalle.presentacionVenta || ''}</li>
                      ))}
                    </ul>
                  </td>
                  <td>{soles(Number(venta.total ?? venta.Total ?? 0))}</td>
                  <td>{venta.metodoPago || '—'}</td>
                  <td>
                    <div className="historial-receta-celda">
                      {venta.tipoVenta === 'CON_RECETA' && venta.receta?.recetaFotocopiadaBase64 && (
                        <button
                          className="historial-ver-btn"
                          type="button"
                          onClick={() => abrirVista(venta.receta?.recetaFotocopiadaBase64)}
                        >
                          Ver copia
                        </button>
                      )}
                      <button
                        className="historial-ver-btn"
                        type="button"
                        disabled={descargandoId === venta.id}
                        onClick={() => void descargarComprobante(venta)}
                      >
                        {descargandoId === venta.id ? 'Generando…' : 'Descargar PDF'}
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {vistaPrevia && (
        <div className="historial-modal-overlay" onClick={cerrarVista} role="dialog" aria-modal="true" aria-label="Copia de receta">
          <div className="historial-modal" onClick={(e) => e.stopPropagation()}>
            <div className="historial-modal-cabecera">
              <strong>Copia de receta</strong>
              <button className="historial-modal-cerrar" type="button" onClick={cerrarVista} aria-label="Cerrar">✕</button>
            </div>
            <div className="historial-modal-contenido">
              {(() => {
                const mime = tipoMimeDesdeBase64(vistaPrevia);
                if (mime && mime.startsWith('image/')) {
                  return <img className="historial-modal-imagen" src={`data:${mime};base64,${vistaPrevia}`} alt="Copia de receta" />;
                }
                if (mime === 'application/pdf') {
                  return <iframe className="historial-modal-pdf" title="Copia de receta" src={`data:application/pdf;base64,${vistaPrevia}`} />;
                }
                return <p className="historial-modal-sin-vista">No se puede previsualizar este tipo de archivo.</p>;
              })()}
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

export default HistorialVentas;
