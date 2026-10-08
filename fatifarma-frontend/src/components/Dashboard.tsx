import React, { Suspense, lazy, useEffect, useState } from 'react';
import axios from 'axios';
import '../styles/dashboard.css';

const ReportCharts = lazy(() => import('./ReportCharts'));
const VentaModule = lazy(() => import('./VentaModule'));
const HistorialVentas = lazy(() => import('./HistorialVentas'));

interface Producto {
  id?: number;
  nombre: string;
  formaFarmaceutica?: string;
  presentacion?: string;
  unidadInventario?: string;
  unidadStock?: string;
  unidadesPorBlister?: number;
  unidadesPorCaja?: number;
  stockMinimo?: number;
  fiscalizadoDigemid?: boolean;
  registroSanitario?: string;
  codigoMedicamento?: string;
  tipoMedicamento?: 'GENERICO' | 'MARCA';
  laboratorio?: string;
  categoria?: { id?: number; nombre?: string; nombreCategoria?: string };
}

interface Lote {
  id?: number;
  producto?: Producto;
  codigoLote?: string;
  cantidad?: number;
  precioVenta?: number;
  fechaVencimiento?: string;
  usuarioRegistro?: string;
  ubicacionAnaquel?: string;
  sucursal?: { id?: number; nombreSucursal?: string };
  proveedor?: { id?: number; razonsocial?: string; razonSocial?: string; ruc?: string };
}

interface DetalleVentaReporte {
  productoNombre: string;
  cantidad: number;
  precioUnitario: number;
}

interface VentaReporte {
  id?: number;
  fechaVenta?: string;
  total?: number;
  Total?: number;
  detalles?: DetalleVentaReporte[];
}

interface Categoria { id: number; nombreCategoria: string; }
interface Sucursal { id: number; nombreSucursal: string; }
interface Proveedor { id: number; razonsocial?: string; razonSocial?: string; ruc?: string; }

const fechaLocalInput = (date: Date) => {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
};

const formatSoles = (amount: number) => new Intl.NumberFormat('es-PE', {
  style: 'currency',
  currency: 'PEN'
}).format(amount);

// Un producto sin fila en medicamentos aun no fue clasificado: se distingue de
// un generico porque forzar "Generico" seria afirmar una clasificacion inexistente.
const etiquetaTipoMedicamento = (tipo?: 'GENERICO' | 'MARCA') => {
  if (!tipo) return 'Sin clasificar';
  return tipo === 'MARCA' ? 'Marca' : 'Genérico';
};

const claseTipoMedicamento = (tipo?: 'GENERICO' | 'MARCA') => {
  if (!tipo) return 'status-pill';
  return tipo === 'MARCA' ? 'status-pill status-warning' : 'status-pill status-ok';
};

// Los atributos min del navegador ya bloquean el envio, pero el rechazo se
// comprueba tambien aqui para no depender de esa validacion y poder explicar
// el motivo con el mensaje del formulario.
const esNegativo = (valor: string) => {
  if (!valor.trim()) return false;
  const numero = Number(valor);
  return Number.isFinite(numero) && numero < 0;
};

// La autorizacion viaja en la cookie HttpOnly de sesion: no se envia cabecera
const inventoryHeaders = () => ({});

interface DashboardProps {
  usuarioId?: number;
  usuarioAutenticado?: string;
  rolAutenticado?: string;
  onLogout: () => void;
}

export const Dashboard: React.FC<DashboardProps> = ({ 
  usuarioId = 0,
  usuarioAutenticado = 'Usuario', 
  rolAutenticado = 'Usuario',
  onLogout 
}) => {
  const rolRecibido = rolAutenticado.trim().toUpperCase().replace(/^ROLE_/, '');
  const rol = rolRecibido;
  const esPropietaria = rol === 'PROPIETARIO';
  const esFarmaceutico = rol === 'FARMACEUTICO';
  const esTecnica = rol === 'TECNICA';
  const puedeVender = esPropietaria || esTecnica;
  const puedeVerReportes = esPropietaria || esFarmaceutico;
  const puedeVerAlertas = esPropietaria || esFarmaceutico;

  // Estado para controlar la pestaña activa en el menú lateral responsive
  const [activeTab, setActiveTab] = useState<string>('inicio');
  const [inventoryMode, setInventoryMode] = useState<'product' | 'lot'>('product');
  const alertasVistasKey = `fatifarma_alertas_vistas:${usuarioAutenticado.trim().toLowerCase()}`;
  const [alertasDescartadas, setAlertasDescartadas] = useState<string[]>(() => {
    try {
      const guardadas = JSON.parse(localStorage.getItem(alertasVistasKey) || '[]');
      return Array.isArray(guardadas) ? guardadas.filter((id): id is string => typeof id === 'string') : [];
    } catch {
      return [];
    }
  });
  const [menuOpen, setMenuOpen] = useState<boolean>(false);
  const [productos, setProductos] = useState<Producto[]>([]);
  const [lotes, setLotes] = useState<Lote[]>([]);
  const [categorias, setCategorias] = useState<Categoria[]>([]);
  const [sucursales, setSucursales] = useState<Sucursal[]>([]);
  const [proveedores, setProveedores] = useState<Proveedor[]>([]);
  const [ventasReporte, setVentasReporte] = useState<VentaReporte[]>([]);
  const [stockPorSucursalReporte, setStockPorSucursalReporte] = useState<Record<number, number>>({});
  const [cargandoReporte, setCargandoReporte] = useState(false);
  const [errorReporte, setErrorReporte] = useState('');
  const [periodoReporte, setPeriodoReporte] = useState<'diario' | 'semanal' | 'mensual'>('diario');
  const [fechaInicioReporte, setFechaInicioReporte] = useState(() => {
    const firstDay = new Date();
    firstDay.setDate(1);
    return fechaLocalInput(firstDay);
  });
  const [fechaFinReporte, setFechaFinReporte] = useState(() => fechaLocalInput(new Date()));
  const [cargandoInventario, setCargandoInventario] = useState(true);
  const [errorInventario, setErrorInventario] = useState('');
  const [mensajeProducto, setMensajeProducto] = useState('');
  const [productoEditando, setProductoEditando] = useState<Producto | null>(null);
  const [loteEditando, setLoteEditando] = useState<Lote | null>(null);
  const [productoForm, setProductoForm] = useState({
    nombre: '', categoriaId: '', formaFarmaceutica: '', presentacion: '',
    unidadInventario: '', unidadStock: '', unidadesPorBlister: '', unidadesPorCaja: '', stockMinimo: '0',
    fiscalizadoDigemid: false, registroSanitario: '', codigoMedicamento: '',
    tipoMedicamento: 'GENERICO', laboratorio: ''
  });
  const [categoriaNueva, setCategoriaNueva] = useState('');
  const [proveedorForm, setProveedorForm] = useState({ ruc: '', razonsocial: '', telefono: '', email: '' });
  const [loteForm, setLoteForm] = useState({ productoId: '', sucursalId: '', proveedorId: '', codigoLote: '', cantidad: '', precioVenta: '', fechaVencimiento: '', ubicacionAnaquel: '' });

  const cargarInventario = async (mostrarCarga = true) => {
    if (mostrarCarga) {
      setCargandoInventario(true);
      setErrorInventario('');
    }
    try {
      const [catalogo, existencias, categoriasResponse, sucursalesResponse, proveedoresResponse] = await Promise.all([
        axios.get<Producto[]>('/api/v1/inventario/consultar', { headers: inventoryHeaders() }),
        axios.get<Lote[]>('/api/v1/inventario/lotes/1', { headers: inventoryHeaders() }),
        axios.get<Categoria[]>('/api/v1/inventario/categorias', { headers: inventoryHeaders() }),
        axios.get<Sucursal[]>('/api/v1/inventario/sucursales', { headers: inventoryHeaders() }),
        axios.get<Proveedor[]>('/api/v1/inventario/proveedores', { headers: inventoryHeaders() })
      ]);
      setProductos(catalogo.data || []);
      setLotes(existencias.data || []);
      setCategorias(categoriasResponse.data || []);
      setSucursales(sucursalesResponse.data || []);
      setProveedores(proveedoresResponse.data || []);
    } catch {
      setErrorInventario('No se pudo cargar el inventario. Intenta actualizar la vista.');
    } finally {
      if (mostrarCarga) setCargandoInventario(false);
    }
  };

  const cargarDatosReporte = async () => {
    setCargandoReporte(true);
    setErrorReporte('');
    try {
      const [ventasResponse, sucursalesResponse] = await Promise.all([
        axios.get<VentaReporte[]>('/api/v1/ventas', { headers: inventoryHeaders() }),
        sucursales.length > 0
          ? Promise.resolve({ data: sucursales })
          : axios.get<Sucursal[]>('/api/v1/inventario/sucursales', { headers: inventoryHeaders() })
      ]);
      const existenciasPorSucursal = await Promise.all((sucursalesResponse.data || []).map(async (sucursal) => {
        const existencias = await axios.get<Lote[]>(`/api/v1/inventario/lotes/${sucursal.id}`, { headers: inventoryHeaders() });
        return [sucursal.id, (existencias.data || []).reduce((total, lote) => total + (lote.cantidad || 0), 0)] as const;
      }));
      setVentasReporte(ventasResponse.data || []);
      setStockPorSucursalReporte(Object.fromEntries(existenciasPorSucursal));
    } catch {
      setErrorReporte('No se pudieron cargar las ventas y existencias para el reporte.');
    } finally {
      setCargandoReporte(false);
    }
  };

  useEffect(() => {
    let activo = true;
    queueMicrotask(() => {
      if (activo) void cargarInventario(false);
    });
    return () => { activo = false; };
  }, []);

  const descartarAlerta = (id: string) => {
    setAlertasDescartadas((actuales) => {
      if (actuales.includes(id)) return actuales;
      const nuevasAlertasVistas = [...actuales, id];
      localStorage.setItem(alertasVistasKey, JSON.stringify(nuevasAlertasVistas));
      return nuevasAlertasVistas;
    });
  };

  const abrirDetalleAlerta = (destino: 'alerta-caducidad' | 'alerta-stock', alertaId?: string) => {
    if (alertaId) descartarAlerta(alertaId);
    setActiveTab('alerta');
    void cargarInventario();
    requestAnimationFrame(() => document.getElementById(destino)?.scrollIntoView({ behavior: 'smooth', block: 'center' }));
  };

  const irARegistro = () => document.getElementById('inventory-registration')?.scrollIntoView({ behavior: 'smooth', block: 'start' });

  const editarProducto = (producto: Producto) => {
    setProductoEditando(producto);
    setLoteEditando(null);
    setInventoryMode('product');
    setProductoForm({
      nombre: producto.nombre || '',
      categoriaId: String(producto.categoria?.id ?? ''),
      formaFarmaceutica: producto.formaFarmaceutica || '',
      presentacion: producto.presentacion || '',
      unidadInventario: producto.unidadInventario || '',
      unidadStock: producto.unidadStock || '',
      unidadesPorBlister: String(producto.unidadesPorBlister ?? ''),
      unidadesPorCaja: String(producto.unidadesPorCaja ?? ''),
      stockMinimo: String(producto.stockMinimo ?? 0),
      fiscalizadoDigemid: Boolean(producto.fiscalizadoDigemid),
      registroSanitario: producto.registroSanitario || '',
      codigoMedicamento: producto.codigoMedicamento || '',
      tipoMedicamento: producto.tipoMedicamento || 'GENERICO',
      laboratorio: producto.laboratorio || ''
    });
    irARegistro();
  };

  const editarLote = (lote: Lote) => {
    setLoteEditando(lote);
    setProductoEditando(null);
    setInventoryMode('lot');
    setLoteForm({
      productoId: String(lote.producto?.id ?? ''),
      sucursalId: String(lote.sucursal?.id ?? ''),
      proveedorId: String(lote.proveedor?.id ?? ''),
      codigoLote: lote.codigoLote || '',
      cantidad: String(lote.cantidad ?? ''),
      precioVenta: String(lote.precioVenta ?? ''),
      fechaVencimiento: lote.fechaVencimiento || '',
      ubicacionAnaquel: lote.ubicacionAnaquel || ''
    });
    irARegistro();
  };

  const cancelarEdicion = () => {
    setProductoEditando(null);
    setLoteEditando(null);
    setProductoForm({ nombre: '', categoriaId: '', formaFarmaceutica: '', presentacion: '', unidadInventario: '', unidadStock: '', unidadesPorBlister: '', unidadesPorCaja: '', stockMinimo: '0', fiscalizadoDigemid: false, registroSanitario: '', codigoMedicamento: '', tipoMedicamento: 'GENERICO', laboratorio: '' });
    setLoteForm({ productoId: '', sucursalId: '', proveedorId: '', codigoLote: '', cantidad: '', precioVenta: '', fechaVencimiento: '', ubicacionAnaquel: '' });
    setMensajeProducto('');
  };

  const registrarProducto = async (event: React.FormEvent) => {
    event.preventDefault();
    setMensajeProducto('');
    const camposProducto = [productoForm.nombre, productoForm.categoriaId, productoForm.formaFarmaceutica, productoForm.presentacion, productoForm.unidadInventario, productoForm.unidadStock, productoForm.stockMinimo, productoForm.registroSanitario, productoForm.codigoMedicamento, productoForm.tipoMedicamento, productoForm.laboratorio];
    if (camposProducto.some((campo) => !campo.trim())) {
      setMensajeProducto('Completa todos los campos del medicamento antes de guardar.');
      return;
    }
    if ([productoForm.unidadesPorBlister, productoForm.unidadesPorCaja, productoForm.stockMinimo].some(esNegativo)) {
      setMensajeProducto('Las unidades por blíster, unidades por caja y stock mínimo no pueden ser negativos.');
      return;
    }
    try {
      const datosProducto = {
        nombre: productoForm.nombre.trim(),
        categoria: { id: Number(productoForm.categoriaId) },
        formaFarmaceutica: productoForm.formaFarmaceutica.trim(),
        presentacion: productoForm.presentacion.trim(),
        unidadInventario: productoForm.unidadInventario.trim(),
        unidadStock: productoForm.unidadStock.trim(),
        unidadesPorBlister: Number(productoForm.unidadesPorBlister) || null,
        unidadesPorCaja: Number(productoForm.unidadesPorCaja) || null,
        stockMinimo: Number(productoForm.stockMinimo),
        fiscalizadoDigemid: productoForm.fiscalizadoDigemid,
        registroSanitario: productoForm.registroSanitario.trim(),
        codigoMedicamento: productoForm.codigoMedicamento.trim(),
        tipoMedicamento: productoForm.tipoMedicamento,
        laboratorio: productoForm.laboratorio.trim()
      };
      if (productoEditando?.id) {
        await axios.put(`/api/v1/inventario/productos/${productoEditando.id}`, datosProducto, { headers: inventoryHeaders() });
      } else {
        await axios.post('/api/v1/inventario/modificar/producto', datosProducto, { headers: inventoryHeaders() });
      }
      setMensajeProducto(productoEditando ? 'Medicamento actualizado correctamente.' : 'Producto registrado correctamente.');
      setProductoEditando(null);
      setProductoForm({ nombre: '', categoriaId: '', formaFarmaceutica: '', presentacion: '', unidadInventario: '', unidadStock: '', unidadesPorBlister: '', unidadesPorCaja: '', stockMinimo: '0', fiscalizadoDigemid: false, registroSanitario: '', codigoMedicamento: '', tipoMedicamento: 'GENERICO', laboratorio: '' });
      await cargarInventario();
    } catch (error: any) {
      setMensajeProducto(error.response?.data || 'No se pudo registrar el producto. Revisa los campos.');
    }
  };

  const registrarCategoria = async () => {
    if (!categoriaNueva.trim()) {
      setMensajeProducto('Ingresa el nombre de la categoría antes de guardar.');
      return;
    }
    setMensajeProducto('');
    try {
      await axios.post('/api/v1/inventario/categorias', { nombreCategoria: categoriaNueva.trim() }, { headers: inventoryHeaders() });
      setCategoriaNueva('');
      setMensajeProducto('Categoría registrada correctamente.');
      await cargarInventario();
    } catch (error: any) { setMensajeProducto(error.response?.data || 'No se pudo registrar la categoría.'); }
  };

  const registrarProveedor = async () => {
    if ([proveedorForm.ruc, proveedorForm.razonsocial, proveedorForm.telefono, proveedorForm.email].some((campo) => !campo.trim())) {
      setMensajeProducto('Completa todos los campos del proveedor antes de guardar.');
      return;
    }
    if (!/^[0-9]{11}$/.test(proveedorForm.ruc.trim())) {
      setMensajeProducto('El RUC debe contener exactamente 11 dígitos.');
      return;
    }
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(proveedorForm.email.trim())) {
      setMensajeProducto('Ingresa un correo válido para el proveedor.');
      return;
    }
    setMensajeProducto('');
    try {
      await axios.post('/api/v1/inventario/proveedores', { ...proveedorForm, ruc: proveedorForm.ruc.trim(), razonsocial: proveedorForm.razonsocial.trim(), telefono: proveedorForm.telefono.trim(), email: proveedorForm.email.trim() }, { headers: inventoryHeaders() });
      setProveedorForm({ ruc: '', razonsocial: '', telefono: '', email: '' });
      setMensajeProducto('Proveedor registrado correctamente.');
      await cargarInventario();
    } catch (error: any) { setMensajeProducto(error.response?.data || 'No se pudo registrar el proveedor.'); }
  };

  const registrarLote = async (event: React.FormEvent) => {
    event.preventDefault();
    setMensajeProducto('');
    if (Object.values(loteForm).some((campo) => !campo.trim())) {
      setMensajeProducto('Completa todos los campos del lote antes de guardar.');
      return;
    }
    if (esNegativo(loteForm.cantidad) || esNegativo(loteForm.precioVenta)) {
      setMensajeProducto('La cantidad y el precio de venta del lote no pueden ser negativos.');
      return;
    }
    try {
      const datosLote = {
        producto: { id: Number(loteForm.productoId) },
        sucursal: { id: Number(loteForm.sucursalId) },
        proveedor: { id: Number(loteForm.proveedorId) },
        codigoLote: loteForm.codigoLote.trim(),
        cantidad: Number(loteForm.cantidad),
        precioVenta: Number(loteForm.precioVenta),
        fechaVencimiento: loteForm.fechaVencimiento,
        usuarioRegistro: loteEditando?.usuarioRegistro || usuarioAutenticado,
        ubicacionAnaquel: loteForm.ubicacionAnaquel.trim() || null
      };
      if (loteEditando?.id) {
        await axios.put(`/api/v1/inventario/lotes/${loteEditando.id}`, datosLote, { headers: inventoryHeaders() });
      } else {
        await axios.post('/api/v1/inventario/lotes', datosLote, { headers: inventoryHeaders() });
      }
      setMensajeProducto(loteEditando ? 'Lote actualizado correctamente.' : 'Lote registrado correctamente.');
      setLoteEditando(null);
setLoteForm({ productoId: '', sucursalId: '', proveedorId: '', codigoLote: '', cantidad: '', precioVenta: '', fechaVencimiento: '', ubicacionAnaquel: '' });
      await cargarInventario();
    } catch (error: any) { setMensajeProducto(error.response?.data || 'No se pudo registrar el lote.'); }
  };

  const stockTotal = lotes.reduce((total, lote) => total + (lote.cantidad || 0), 0);
  const hoy = new Date();
  hoy.setHours(0, 0, 0, 0);
  const diasParaVencer = (fecha: string) => {
    const vencimiento = new Date(`${fecha}T00:00:00`);
    return Math.round((vencimiento.getTime() - hoy.getTime()) / 86400000);
  };
  const lotesCaducados = lotes.filter((lote) => lote.fechaVencimiento && diasParaVencer(lote.fechaVencimiento) < 0);
  const lotesPorVencer = lotes.filter((lote) => {
    if (!lote.fechaVencimiento) return false;
    const dias = diasParaVencer(lote.fechaVencimiento);
    return dias >= 0 && dias <= 30;
  });
  const lotesConAlertaCaducidad = [...lotesCaducados, ...lotesPorVencer]
    .sort((a, b) => diasParaVencer(a.fechaVencimiento || '') - diasParaVencer(b.fechaVencimiento || ''));
  const claveProducto = (producto?: Producto) => producto?.id != null
    ? `id:${producto.id}`
    : producto?.nombre ? `nombre:${producto.nombre.trim().toLowerCase()}` : null;
  const stockPorProducto = new Map<string, number>();
  lotes.forEach((lote) => {
    const clave = claveProducto(lote.producto);
    if (clave) stockPorProducto.set(clave, (stockPorProducto.get(clave) || 0) + (lote.cantidad || 0));
  });
  const resumenStock = productos.map((producto) => {
    const stockActual = stockPorProducto.get(claveProducto(producto) || '') || 0;
    const stockMinimo = producto.stockMinimo ?? 0;
    return { producto, stockActual, stockMinimo, unidadesReponer: Math.max(stockMinimo - stockActual, 0), necesitaReposicion: stockMinimo > 0 && stockActual < stockMinimo };
  });
  const alertasStock = resumenStock
    .filter((item) => item.necesitaReposicion)
    .sort((a, b) => (a.stockActual - a.stockMinimo) - (b.stockActual - b.stockMinimo));
  const descargarReporteReposicion = async () => {
    if (alertasStock.length === 0) return;

    const [{ jsPDF }, { default: autoTable }] = await Promise.all([import('jspdf'), import('jspdf-autotable')]);
    const documento = new jsPDF({ orientation: 'landscape' });
    const ahora = new Date();
    const fechaReporte = ahora.toLocaleDateString('es-PE');
    const fechaArchivo = [ahora.getFullYear(), String(ahora.getMonth() + 1).padStart(2, '0'), String(ahora.getDate()).padStart(2, '0')].join('-');
    documento.setProperties({ title: 'Lista de reposición de medicamentos', subject: 'Medicamentos por debajo del stock mínimo', author: 'Fatifarma' });
    documento.setFontSize(16);
    documento.setTextColor(24, 56, 77);
    documento.text('Lista de reposición de medicamentos', 14, 18);
    documento.setFontSize(10);
    documento.setTextColor(82, 110, 126);
    documento.text(`Sede principal · Fecha: ${fechaReporte} · ${alertasStock.length} medicamentos`, 14, 26);
    autoTable(documento, {
      startY: 34,
      head: [['Medicamento', 'Código', 'Stock actual', 'Stock mínimo', 'Unidades sugeridas para comprar']],
      body: alertasStock.map(({ producto, stockActual, stockMinimo, unidadesReponer }) => [
        producto.nombre,
        producto.codigoMedicamento || 'Sin código',
        `${stockActual} ${producto.unidadStock || producto.unidadInventario || 'unidades'}`,
        `${stockMinimo} ${producto.unidadStock || producto.unidadInventario || 'unidades'}`,
        `${unidadesReponer} ${producto.unidadStock || producto.unidadInventario || 'unidades'}`
      ]),
      theme: 'striped',
      headStyles: { fillColor: [20, 104, 145], textColor: [255, 255, 255], fontStyle: 'bold' },
      alternateRowStyles: { fillColor: [241, 247, 249] },
      styles: { font: 'helvetica', fontSize: 10, cellPadding: 4, overflow: 'linebreak' },
      margin: { left: 14, right: 14 }
    });
    documento.save(`fatifarma-reposicion-${fechaArchivo}.pdf`);
  };
  const alertasEmergentes = [
    ...lotesConAlertaCaducidad.map((lote) => {
      const vencido = diasParaVencer(lote.fechaVencimiento || '') < 0;
      return {
        id: `${vencido ? 'vencido' : 'caducidad'}:${lote.id ?? lote.codigoLote ?? lote.producto?.nombre}:${lote.fechaVencimiento}`,
        tipo: vencido ? 'vencido' as const : 'caducidad' as const,
        titulo: vencido ? 'Medicamento vencido' : 'Alerta de caducidad',
        mensaje: `Lote ${lote.codigoLote || 'sin código'} · ${lote.producto?.nombre || 'Medicamento'} · ${vencido ? 'venció' : 'vence'} el ${lote.fechaVencimiento}.`,
        destino: 'alerta-caducidad' as const
      };
    }),
    ...alertasStock.map(({ producto, stockActual, stockMinimo }) => ({
      id: `stock:${producto.id ?? producto.codigoMedicamento ?? producto.nombre}:${stockActual}:${stockMinimo}`,
      tipo: 'stock' as const,
      titulo: `Alerta de stock: ${producto.nombre}`,
      mensaje: `Quedan ${stockActual} ${producto.unidadStock || producto.unidadInventario || 'unidades'}; mínimo configurado: ${stockMinimo}.`,
      destino: 'alerta-stock' as const
    }))
  ].filter((alerta) => !alertasDescartadas.includes(alerta.id));
  const rangoReporteValido = fechaInicioReporte <= fechaFinReporte;
  const ventasFiltradasReporte = ventasReporte.filter((venta) => {
    const fechaVenta = venta.fechaVenta?.slice(0, 10) || '';
    return rangoReporteValido && fechaVenta >= fechaInicioReporte && fechaVenta <= fechaFinReporte;
  });
  const ventasAgrupadas = new Map<string, { fecha: string; ventas: number; unidades: number; ingresos: number }>();
  const resumenPorProducto = new Map<string, { nombre: string; cantidad: number; ingresos: number }>();
  let unidadesVendidasReporte = 0;
  let ingresosReporte = 0;

  ventasFiltradasReporte.forEach((venta) => {
    const fechaVenta = venta.fechaVenta?.slice(0, 10) || '';
    if (!fechaVenta) return;
    const fechaGrupo = new Date(`${fechaVenta}T00:00:00`);
    if (periodoReporte === 'semanal') fechaGrupo.setDate(fechaGrupo.getDate() - ((fechaGrupo.getDay() + 6) % 7));
    if (periodoReporte === 'mensual') fechaGrupo.setDate(1);
    const claveGrupo = fechaLocalInput(fechaGrupo);
    const detalles = venta.detalles || [];
    const unidadesVenta = detalles.reduce((total, detalle) => total + (detalle.cantidad || 0), 0);
    const ingresoDetalles = detalles.reduce((total, detalle) => total + (detalle.cantidad || 0) * (detalle.precioUnitario || 0), 0);
    const ingresoVenta = Number(venta.total ?? venta.Total ?? ingresoDetalles);
    const grupo = ventasAgrupadas.get(claveGrupo) || { fecha: claveGrupo, ventas: 0, unidades: 0, ingresos: 0 };
    grupo.ventas += 1;
    grupo.unidades += unidadesVenta;
    grupo.ingresos += ingresoVenta;
    ventasAgrupadas.set(claveGrupo, grupo);
    unidadesVendidasReporte += unidadesVenta;
    ingresosReporte += ingresoVenta;

    detalles.forEach((detalle) => {
      const nombre = detalle.productoNombre || 'Medicamento';
      const resumen = resumenPorProducto.get(nombre) || { nombre, cantidad: 0, ingresos: 0 };
      resumen.cantidad += detalle.cantidad || 0;
      resumen.ingresos += (detalle.cantidad || 0) * (detalle.precioUnitario || 0);
      resumenPorProducto.set(nombre, resumen);
    });
  });

  const datosVentasPorPeriodo = Array.from(ventasAgrupadas.values())
    .sort((a, b) => a.fecha.localeCompare(b.fecha))
    .map((grupo) => {
      const fecha = new Date(`${grupo.fecha}T00:00:00`);
      const etiqueta = periodoReporte === 'mensual'
        ? fecha.toLocaleDateString('es-PE', { month: 'short', year: 'numeric' })
        : periodoReporte === 'semanal'
          ? `Sem. ${fecha.toLocaleDateString('es-PE', { day: '2-digit', month: 'short' })}`
          : fecha.toLocaleDateString('es-PE', { weekday: 'short', day: '2-digit' });
      return { ...grupo, etiqueta };
    });
  const datosResumenVentas = Array.from(resumenPorProducto.values())
    .sort((a, b) => b.ingresos - a.ingresos)
    .map((resumen) => {
      const producto = productos.find((item) => item.nombre.trim().toLowerCase() === resumen.nombre.trim().toLowerCase());
      return {
        ...resumen,
        presentacion: producto?.presentacion || producto?.unidadStock || producto?.unidadInventario || 'Unidad',
        porcentaje: ingresosReporte > 0 ? (resumen.ingresos / ingresosReporte) * 100 : 0
      };
    });
  const datosStockPorSucursal = sucursales.map((sucursal) => ({
    sucursal: sucursal.nombreSucursal,
    stock: stockPorSucursalReporte[sucursal.id] || 0
  }));

  return (
    <div className="dashboard-container">
      {/* 📱 BOTÓN DE MENÚ HAMBURGUESA (Solo visible en celulares y tablets) */}
      <button className="menu-toggle-btn" onClick={() => setMenuOpen(!menuOpen)}>
        {menuOpen ? '✕ Ocultar Menú' : '☰ Mostrar Menú'}
      </button>

      {/* 🧭 PANEL LATERAL IZQUIERDO RESPONSIVE */}
      <aside className={`sidebar-panel ${menuOpen ? 'menu-expanded' : ''}`}>
        <div className="sidebar-header">
          <img src="/logo.png" alt="Botica Fatifarma" className="sidebar-logo" />
          <p className="sidebar-slogan">La Botica que cuida tu salud</p>
        </div>

        <nav className="sidebar-menu-nav">
          <button className={`menu-nav-item ${activeTab === 'inicio' ? 'active-tab' : ''}`} onClick={() => { setActiveTab('inicio'); setMenuOpen(false); }}>
            <span className="item-icon">🏠</span> Inicio
          </button>
          
          {(esPropietaria || esFarmaceutico) && (
            <button className={`menu-nav-item ${activeTab === 'inventario' ? 'active-tab' : ''}`} onClick={() => { setActiveTab('inventario'); setMenuOpen(false); }}>
              <span className="item-icon">💊</span> Inventario
            </button>
          )}
          
          {puedeVender && (
            <button className={`menu-nav-item ${activeTab === 'venta' ? 'active-tab' : ''}`} onClick={() => { setActiveTab('venta'); setMenuOpen(false); }}>
              <span className="item-icon">📊</span> Venta
            </button>
          )}
          
          {puedeVender && (
            <button className={`menu-nav-item ${activeTab === 'historial' ? 'active-tab' : ''}`} onClick={() => { setActiveTab('historial'); setMenuOpen(false); }}>
              <span className="item-icon">🧾</span> Historial
            </button>
          )}
          
          {puedeVerReportes && (
            <button className={`menu-nav-item ${activeTab === 'reporte' ? 'active-tab' : ''}`} onClick={() => { setActiveTab('reporte'); setMenuOpen(false); void cargarDatosReporte(); }}>
              <span className="item-icon">📋</span> Reporte
            </button>
          )}
          
          {puedeVerAlertas && (
            <button className={`menu-nav-item ${activeTab === 'alerta' ? 'active-tab' : ''}`} onClick={() => { setActiveTab('alerta'); setMenuOpen(false); void cargarInventario(); }}>
              <span className="item-icon">🔔</span> Alerta
            </button>
          )}
        </nav>

        <div className="sidebar-footer-box">
          <button className="btn-logout-danger" onClick={onLogout}>
            🚪 Cerrar Sesión
          </button>
        </div>
      </aside>

      {/* 🖥️ ÁREA DE TRABAJO PRINCIPAL DERECHA */}
      <main className="main-work-space">
        
        {/* 🗄️ PARTE SUPERIOR: CABECERA DE USUARIO */}
        <header className="dashboard-top-header">
          <div className="user-greeting-box">
            <span className="greeting-text">Bienvenido de nuevo</span>
            <h1 className="user-name-title">{usuarioAutenticado}</h1>
          </div>

          <div className="user-profile-badge">
            <div className="profile-text-info">
              <span className="profile-role-tag">{rolAutenticado}</span>
            </div>
            <div className="profile-avatar-circle">👤</div>
          </div>
        </header>

        {/* 🎛️ CONTENEDOR CENTRAL MODULAR (SALIDA EN BLANCO PARA INICIO) */}
        <section className="dashboard-center-content">
          {activeTab === 'inicio' && (
            <div className="inventory-dashboard-home">
              <div className="inventory-metrics-grid">
                <article className="inventory-metric metric-stock"><span>▥</span><div><small>Stock total</small><strong>{stockTotal.toLocaleString('es-PE')}</strong><em>unidades</em></div></article>
                <article className="inventory-metric metric-lots"><span>⌘</span><div><small>Productos por lote</small><strong>{lotes.length}</strong><em>lotes registrados</em></div></article>
                <article className="inventory-metric metric-expiry"><span>△</span><div><small>Próximos a vencer</small><strong>{lotesPorVencer.length}</strong><em>{lotesCaducados.length} vencidos</em></div></article>
                <article className="inventory-metric metric-products"><span>▦</span><div><small>Catálogo activo</small><strong>{productos.length}</strong><em>productos</em></div></article>
              </div>
              <div className="home-reference-grid">
                <section className="dashboard-panel home-catalog-panel"><div className="panel-heading"><div><span className="panel-kicker">Inventario</span><h2>Productos destacados</h2></div><button className="panel-action" onClick={() => setActiveTab('inventario')}>Ver todos</button></div>{cargandoInventario ? <p className="panel-empty">Cargando catálogo...</p> : productos.length === 0 ? <p className="panel-empty">Aún no hay productos registrados.</p> : <div className="home-product-list">{productos.slice(0, 5).map((producto) => <div className="home-product-row" key={producto.id || producto.nombre}><strong>{producto.nombre}</strong><span>{producto.categoria?.nombreCategoria || producto.categoria?.nombre || 'Medicamento'}</span></div>)}</div>}</section>
                <section className="dashboard-panel daily-summary-panel"><div className="panel-heading"><div><span className="panel-kicker">Resumen del día</span><h2>Actividad operativa</h2></div><span className="summary-status">En línea</span></div><div className="summary-stat-grid"><div><span>Ventas registradas</span><strong>0</strong><small>Consulta el módulo Venta</small></div><div><span>Productos vendidos</span><strong>0</strong><small>Sin movimientos hoy</small></div><div><span>Lotes próximos</span><strong>{lotesPorVencer.length}</strong><small>Requieren seguimiento</small></div></div></section>
              </div>
                <section className="dashboard-panel sales-summary-panel"><div className="panel-heading"><div><span className="panel-kicker">Actividad comercial</span><h2>Resumen de ventas</h2></div><button className="panel-action" onClick={() => { setActiveTab('reporte'); void cargarDatosReporte(); }}>Ver reportes</button></div><div className="sales-placeholder"><span>▤</span><div><strong>El resumen aparecerá cuando existan ventas registradas</strong><p>Esta sección queda reservada para productos vendidos, ingresos y participación del total.</p></div></div></section>
              {errorInventario && <div className="inventory-error">{errorInventario}<button onClick={() => void cargarInventario()}>Reintentar</button></div>}
            </div>
          )}

          {activeTab === 'inventario' && (
            <div className="inventory-module-view">
              <div className="inventory-metrics-grid">
                <article className="inventory-metric metric-stock"><span>▥</span><div><small>Stock total</small><strong>{stockTotal.toLocaleString('es-PE')}</strong><em>unidades</em></div></article>
                <article className="inventory-metric metric-lots"><span>⌘</span><div><small>Productos por lote</small><strong>{lotes.length}</strong><em>lotes registrados</em></div></article>
                <article className="inventory-metric metric-expiry"><span>△</span><div><small>Próximos a vencer</small><strong>{lotesPorVencer.length}</strong><em>próximos 30 días</em></div></article>
                <article className="inventory-metric metric-products"><span>▦</span><div><small>Catálogo activo</small><strong>{productos.length}</strong><em>productos</em></div></article>
              </div>
              <div className="inventory-quick-grid">
                <section className="dashboard-panel category-quick-panel"><div className="panel-heading"><div><span className="panel-kicker">Catálogo maestro</span><h2>Agregar categoría</h2></div><span className="inventory-count">{categorias.length} disponibles</span></div><form className="category-quick-form" onSubmit={(event) => { event.preventDefault(); void registrarCategoria(); }}><input required value={categoriaNueva} onChange={(event) => setCategoriaNueva(event.target.value)} placeholder="Nombre de la nueva categoría" /><button className="primary-inventory-button" type="submit">Agregar categoría</button></form></section>
                <section className="dashboard-panel category-quick-panel"><div className="panel-heading"><div><span className="panel-kicker">Catálogo de suministros</span><h2>Agregar proveedor</h2></div><span className="inventory-count">{proveedores.length} disponibles</span></div><form className="provider-quick-form" onSubmit={(event) => { event.preventDefault(); void registrarProveedor(); }}><input required value={proveedorForm.razonsocial} onChange={(event) => setProveedorForm({ ...proveedorForm, razonsocial: event.target.value })} placeholder="Razón social" /><input required maxLength={11} pattern="[0-9]{11}" value={proveedorForm.ruc} onChange={(event) => setProveedorForm({ ...proveedorForm, ruc: event.target.value })} placeholder="RUC de 11 dígitos" /><input required value={proveedorForm.telefono} onChange={(event) => setProveedorForm({ ...proveedorForm, telefono: event.target.value })} placeholder="Teléfono" /><input required type="email" value={proveedorForm.email} onChange={(event) => setProveedorForm({ ...proveedorForm, email: event.target.value })} placeholder="Correo" /><button className="primary-inventory-button" type="submit">Agregar proveedor</button></form></section>
              </div>
              <div id="inventory-registration" className="inventory-module-heading"><div><span className="panel-kicker">{productoEditando || loteEditando ? 'Edición en curso' : 'Registro rápido'}</span><h2>{productoEditando ? `Medicamento: ${productoEditando.nombre}` : loteEditando ? `Lote: ${loteEditando.codigoLote}` : 'Registrar en inventario'}</h2></div><div className="inventory-mode-switch" role="radiogroup" aria-label="Tipo de registro"><label><input type="radio" name="inventoryMode" value="product" checked={inventoryMode === 'product'} disabled={Boolean(loteEditando)} onChange={() => setInventoryMode('product')} /><span>Producto</span></label><label><input type="radio" name="inventoryMode" value="lot" checked={inventoryMode === 'lot'} disabled={Boolean(productoEditando)} onChange={() => setInventoryMode('lot')} /><span>Lote</span></label></div>{(productoEditando || loteEditando) && <button className="inventory-cancel-button" type="button" onClick={cancelarEdicion}>Cancelar</button>}<button className="refresh-button" title="Actualizar inventario" onClick={() => void cargarInventario()}>↻</button></div>
              {!productoEditando && !loteEditando && inventoryMode === 'product' && <div className="inventory-edit-picker"><label htmlFor="existing-product-picker"><span>¿Necesitas corregir un medicamento?</span><select id="existing-product-picker" aria-label="Seleccionar medicamento para modificar" value="" disabled={productos.length === 0} onChange={(event) => { const producto = productos.find((item) => String(item.id) === event.target.value); if (producto) editarProducto(producto); }}><option value="" disabled>{productos.length === 0 ? 'No hay medicamentos registrados' : 'Selecciona un medicamento'}</option>{productos.map((producto) => <option key={producto.id} value={producto.id}>{producto.nombre}</option>)}</select></label></div>}
              {!productoEditando && !loteEditando && inventoryMode === 'lot' && <div className="inventory-edit-picker"><label htmlFor="existing-lot-picker"><span>¿Necesitas corregir un lote?</span><select id="existing-lot-picker" aria-label="Seleccionar lote para modificar" value="" disabled={lotes.length === 0} onChange={(event) => { const lote = lotes.find((item) => String(item.id) === event.target.value); if (lote) editarLote(lote); }}><option value="" disabled>{lotes.length === 0 ? 'No hay lotes registrados' : 'Selecciona un lote'}</option>{lotes.map((lote) => <option key={lote.id} value={lote.id}>{lote.codigoLote || 'Sin código'} · {lote.producto?.nombre || 'Medicamento'}</option>)}</select></label></div>}
              <section className="dashboard-panel inventory-form-panel lot-form-panel"><div className="panel-heading"><div><span className="panel-kicker">Trazabilidad</span><h2>Registrar lote</h2></div><span className="inventory-count">{sucursales.length} sucursales</span></div><form className="inventory-product-form" onSubmit={registrarLote}><div className="form-column"><label>Producto<select required value={loteForm.productoId} onChange={(event) => setLoteForm({ ...loteForm, productoId: event.target.value })}><option value="">Selecciona un producto</option>{productos.map((producto) => <option key={producto.id} value={producto.id}>{producto.nombre}</option>)}</select></label><label>Sucursal<select required value={loteForm.sucursalId} onChange={(event) => setLoteForm({ ...loteForm, sucursalId: event.target.value })}><option value="">Selecciona una sucursal</option>{sucursales.map((sucursal) => <option key={sucursal.id} value={sucursal.id}>{sucursal.nombreSucursal}</option>)}</select></label><label>Proveedor<select required value={loteForm.proveedorId} onChange={(event) => setLoteForm({ ...loteForm, proveedorId: event.target.value })}><option value="">Selecciona un proveedor</option>{proveedores.map((proveedor) => <option key={proveedor.id} value={proveedor.id}>{proveedor.razonsocial || proveedor.razonSocial || proveedor.ruc}</option>)}</select></label></div><div className="form-column"><label>Código de lote<input required value={loteForm.codigoLote} onChange={(event) => setLoteForm({ ...loteForm, codigoLote: event.target.value })} placeholder="Ej. LOTE-2025-001" /></label><label>Cantidad<input required type="number" min="1" value={loteForm.cantidad} onChange={(event) => setLoteForm({ ...loteForm, cantidad: event.target.value })} /></label><label>Precio de venta<input required type="number" min="0" step="0.01" value={loteForm.precioVenta} onChange={(event) => setLoteForm({ ...loteForm, precioVenta: event.target.value })} /></label><label>Vencimiento<input required type="date" value={loteForm.fechaVencimiento} onChange={(event) => setLoteForm({ ...loteForm, fechaVencimiento: event.target.value })} /></label><label>Ubicación anaquel<input value={loteForm.ubicacionAnaquel} onChange={(event) => setLoteForm({ ...loteForm, ubicacionAnaquel: event.target.value })} placeholder="Ej. Pasillo 3" /></label><button className="primary-inventory-button form-submit" type="submit">Registrar lote</button></div></form></section>
              <section className="dashboard-panel inventory-form-panel"><div className="panel-heading"><div><span className="panel-kicker">Catálogo maestro</span><h2>Registrar producto</h2></div>{mensajeProducto && <span className="form-feedback">{mensajeProducto}</span>}</div><form className="inventory-product-form" onSubmit={registrarProducto}><div className="form-column"><label>Producto<input required value={productoForm.nombre} onChange={(event) => setProductoForm({ ...productoForm, nombre: event.target.value })} placeholder="Nombre del medicamento" /></label><label>Categoría<select required value={productoForm.categoriaId} onChange={(event) => setProductoForm({ ...productoForm, categoriaId: event.target.value })}><option value="">Selecciona una categoría</option>{categorias.map((categoria) => <option key={categoria.id} value={categoria.id}>{categoria.nombreCategoria}</option>)}</select></label><label>Forma farmacéutica<input value={productoForm.formaFarmaceutica} onChange={(event) => setProductoForm({ ...productoForm, formaFarmaceutica: event.target.value })} placeholder="Tableta, jarabe..." /></label><label>Presentación<input value={productoForm.presentacion} onChange={(event) => setProductoForm({ ...productoForm, presentacion: event.target.value })} placeholder="500 mg / caja x 20" /></label><label>Código medicamento<input value={productoForm.codigoMedicamento} onChange={(event) => setProductoForm({ ...productoForm, codigoMedicamento: event.target.value })} placeholder="Código interno" /></label><label>Tipo de medicamento<select required value={productoForm.tipoMedicamento} onChange={(event) => setProductoForm({ ...productoForm, tipoMedicamento: event.target.value as 'GENERICO' | 'MARCA' })}><option value="GENERICO">Genérico</option><option value="MARCA">Marca</option></select></label><label>Laboratorio<input required value={productoForm.laboratorio} onChange={(event) => setProductoForm({ ...productoForm, laboratorio: event.target.value })} placeholder="Laboratorio fabricante" /></label></div><div className="form-column"><label>Unidad de inventario<input required value={productoForm.unidadInventario} onChange={(event) => setProductoForm({ ...productoForm, unidadInventario: event.target.value })} placeholder="Caja, frasco..." /></label><label>Unidad de stock<input required value={productoForm.unidadStock} onChange={(event) => setProductoForm({ ...productoForm, unidadStock: event.target.value })} placeholder="Unidad, tableta..." /></label><label>Unidades por blíster<input type="number" min="1" value={productoForm.unidadesPorBlister} onChange={(event) => setProductoForm({ ...productoForm, unidadesPorBlister: event.target.value })} placeholder="Opcional; ej. 10" /></label><label>Unidades por caja<input type="number" min="1" value={productoForm.unidadesPorCaja} onChange={(event) => setProductoForm({ ...productoForm, unidadesPorCaja: event.target.value })} placeholder="Opcional; ej. 100" /></label><label>Stock mínimo<input required type="number" min="0" value={productoForm.stockMinimo} onChange={(event) => setProductoForm({ ...productoForm, stockMinimo: event.target.value })} /></label><label>Registro sanitario<input value={productoForm.registroSanitario} onChange={(event) => setProductoForm({ ...productoForm, registroSanitario: event.target.value })} placeholder="Registro DIGEMID" /></label><label className="checkbox-field"><input type="checkbox" checked={productoForm.fiscalizadoDigemid} onChange={(event) => setProductoForm({ ...productoForm, fiscalizadoDigemid: event.target.checked })} /> Producto fiscalizado DIGEMID</label><button className="primary-inventory-button form-submit" type="submit">Registrar producto</button></div></form></section>
              <section className="dashboard-panel inventory-table-panel"><div className="panel-heading"><h2>Productos registrados</h2><span className="inventory-count">{productos.length} registros</span></div><div className="table-scroll"><table><thead><tr><th>Producto</th><th>Categoría</th><th>Forma</th><th>Presentación</th><th>Unidad</th><th>Stock mínimo</th><th>Fiscalizado</th><th>Registro sanitario</th><th>Código</th><th>Tipo</th><th>Laboratorio</th><th>Acciones</th></tr></thead><tbody>{productos.map((producto) => <tr key={producto.id || producto.nombre}><td><strong>{producto.nombre}</strong></td><td>{producto.categoria?.nombreCategoria || producto.categoria?.nombre || '—'}</td><td>{producto.formaFarmaceutica || '—'}</td><td>{producto.presentacion || '—'}</td><td>{producto.unidadStock || producto.unidadInventario || '—'}</td><td>{producto.stockMinimo ?? '—'}</td><td><span className={producto.fiscalizadoDigemid ? 'status-pill status-warning' : 'status-pill status-ok'}>{producto.fiscalizadoDigemid ? 'Sí' : 'No'}</span></td><td>{producto.registroSanitario || '—'}</td><td>{producto.codigoMedicamento || '—'}</td><td><span className={claseTipoMedicamento(producto.tipoMedicamento)}>{etiquetaTipoMedicamento(producto.tipoMedicamento)}</span></td><td>{producto.laboratorio || '—'}</td><td><button className="inventory-edit-button" type="button" onClick={() => editarProducto(producto)}>Editar</button></td></tr>)}</tbody></table></div></section>
              <section className="dashboard-panel inventory-table-panel"><div className="panel-heading"><h2>Lotes por sede principal</h2><span className="inventory-count">{lotes.length} registros</span></div><div className="table-scroll"><table><thead><tr><th>Producto</th><th>Lote</th><th>Cantidad</th><th>Precio</th><th>Vencimiento</th><th>Ubicación</th><th>Proveedor</th><th>Sucursal</th><th>Registrado por</th><th>Acciones</th></tr></thead><tbody>{lotes.length === 0 ? <tr><td colSpan={10} className="empty-table-cell">No hay lotes registrados para esta sede.</td></tr> : lotes.map((lote) => <tr key={lote.id || lote.codigoLote}><td><strong>{lote.producto?.nombre || '—'}</strong></td><td>{lote.codigoLote || '—'}</td><td>{lote.cantidad ?? 0}</td><td>{lote.precioVenta ? `S/ ${lote.precioVenta.toFixed(2)}` : '—'}</td><td>{lote.fechaVencimiento || '—'}</td><td>{lote.ubicacionAnaquel || '—'}</td><td>{lote.proveedor?.razonsocial || lote.proveedor?.razonSocial || '—'}</td><td>{lote.sucursal?.nombreSucursal || '—'}</td><td>{lote.usuarioRegistro || '—'}</td><td><button className="inventory-edit-button" type="button" onClick={() => editarLote(lote)}>Editar</button></td></tr>)}</tbody></table></div></section>
            </div>
          )}

          {activeTab === 'venta' && (
            <Suspense fallback={<div className="report-empty-state">Cargando caja de ventas…</div>}>
              <VentaModule usuarioId={usuarioId} usuarioNombre={usuarioAutenticado} productos={productos.map(p => ({ ...p, fiscalizado: p.fiscalizadoDigemid }))} sucursales={sucursales} stockTotal={stockTotal} lotes={lotes.length} lotesPorVencer={lotesPorVencer.length} alertasStock={alertasStock.length} onVentaRegistrada={async () => { await cargarInventario(); }} onVerHistorial={() => { setActiveTab('historial'); setMenuOpen(false); }} />
            </Suspense>
          )}

          {activeTab === 'historial' && (
            <Suspense fallback={<div className="report-empty-state">Cargando historial de ventas…</div>}>
              <HistorialVentas />
            </Suspense>
          )}

          {activeTab === 'reporte' && (
            <div className="report-dashboard">
              <div className="report-page-heading">
                <div><span className="panel-kicker">Análisis comercial</span><h2>Reportes</h2></div>
                <button className="refresh-button" type="button" title="Actualizar reportes" onClick={() => void cargarDatosReporte()}>↻</button>
              </div>
              <section className="report-filter-bar" aria-label="Filtros del reporte">
                <label className="report-date-field"><span>Desde</span><input type="date" value={fechaInicioReporte} max={fechaFinReporte} onChange={(event) => setFechaInicioReporte(event.target.value)} /></label>
                <label className="report-date-field"><span>Hasta</span><input type="date" value={fechaFinReporte} min={fechaInicioReporte} onChange={(event) => setFechaFinReporte(event.target.value)} /></label>
                <div className="report-presentation-control" role="group" aria-label="Tipo de presentación">
                  <span>Tipo de presentación</span>
                  <div><button className="selected" type="button" aria-pressed="true">Unidad</button><button type="button" disabled title="No hay equivalencia de blíster configurada">Blíster</button><button type="button" disabled title="No hay equivalencia de caja configurada">Caja</button></div>
                </div>
                <button className="report-apply-button" type="button" disabled={!rangoReporteValido || cargandoReporte} onClick={() => void cargarDatosReporte()}>{cargandoReporte ? 'Cargando…' : 'Aplicar'}</button>
              </section>
              {errorReporte && <div className="inventory-error" role="alert">{errorReporte}<button type="button" onClick={() => void cargarDatosReporte()}>Reintentar</button></div>}
              {!rangoReporteValido && <p className="report-validation-message">La fecha inicial debe ser anterior a la fecha final.</p>}
              <div className="report-chart-grid">
                <section className="dashboard-panel report-chart-panel">
                  <div className="report-chart-heading"><div><span className="panel-kicker">Ingresos</span><h3>Ventas por período</h3><small>{unidadesVendidasReporte.toLocaleString('es-PE')} unidades · {formatSoles(ingresosReporte)}</small></div><div className="report-period-switch" role="group" aria-label="Agrupar ventas por período">{(['diario', 'semanal', 'mensual'] as const).map((periodo) => <button key={periodo} type="button" className={periodoReporte === periodo ? 'selected' : ''} aria-pressed={periodoReporte === periodo} onClick={() => setPeriodoReporte(periodo)}>{periodo === 'diario' ? 'Diario' : periodo === 'semanal' ? 'Semanal' : 'Mensual'}</button>)}</div></div>
                  <Suspense fallback={<p className="report-empty-state">Preparando gráfico…</p>}>
                    <ReportCharts type="sales" loading={cargandoReporte} empty={datosVentasPorPeriodo.length === 0} salesData={datosVentasPorPeriodo} stockData={[]} />
                  </Suspense>
                </section>
                <section className="dashboard-panel report-chart-panel">
                  <div className="report-chart-heading"><div><span className="panel-kicker">Existencias actuales</span><h3>Comparativo de stock</h3><small>{datosStockPorSucursal.length} sucursales consultadas</small></div></div>
                  <Suspense fallback={<p className="report-empty-state">Preparando gráfico…</p>}>
                    <ReportCharts type="stock" loading={cargandoReporte} empty={datosStockPorSucursal.length === 0} salesData={[]} stockData={datosStockPorSucursal} />
                  </Suspense>
                </section>
              </div>
              <section className="dashboard-panel report-sales-table-panel">
                <div className="panel-heading"><div><span className="panel-kicker">Detalle del rango</span><h3>Resumen de ventas</h3></div><span className="inventory-count">{datosResumenVentas.length} productos</span></div>
                <div className="table-scroll"><table className="report-sales-table"><thead><tr><th>Producto</th><th>Presentación</th><th>Cantidad vendida</th><th>Ingresos</th><th>% del total</th></tr></thead><tbody>
                  {cargandoReporte ? <tr><td colSpan={5} className="empty-table-cell">Cargando resumen…</td></tr> : datosResumenVentas.length === 0 ? <tr><td colSpan={5} className="empty-table-cell">No hay ventas para resumir en este rango.</td></tr> : datosResumenVentas.map((item) => <tr key={item.nombre}><td><strong>{item.nombre}</strong></td><td>{item.presentacion}</td><td>{item.cantidad.toLocaleString('es-PE')}</td><td>{formatSoles(item.ingresos)}</td><td>{item.porcentaje.toFixed(1)}%</td></tr>)}
                </tbody></table></div>
              </section>
            </div>
          )}

          {activeTab === 'alerta' && (
            <div className="inventory-alerts-page">
              <div className="alerts-page-heading">
                <div><span className="panel-kicker">Monitoreo preventivo</span><h2>Alertas de inventario</h2><p>Existencias y vencimientos de la sede principal.</p></div>
                <button className="refresh-button" type="button" title="Actualizar alertas" onClick={() => void cargarInventario()}>↻</button>
              </div>
              <div className="alerts-summary-grid">
                <article className="alert-summary-card alert-total-stock"><span>▦</span><div><small>Stock total</small><strong>{stockTotal.toLocaleString('es-PE')}</strong><em>unidades disponibles</em></div></article>
                <article className="alert-summary-card alert-product-count"><span>＋</span><div><small>Medicamentos</small><strong>{productos.length}</strong><em>en el catálogo</em></div></article>
                <article className="alert-summary-card alert-expiry-count"><span>◷</span><div><small>Alertas de caducidad</small><strong>{lotesConAlertaCaducidad.length}</strong><em>{lotesCaducados.length} vencidos · {lotesPorVencer.length} próximos</em></div></article>
                <article className="alert-summary-card alert-low-stock-count"><span>!</span><div className="alert-stock-summary-copy"><small>Stock bajo</small><div className="alert-stock-count-row"><strong>{alertasStock.length}</strong><button className="stock-pdf-button" type="button" onClick={descargarReporteReposicion} disabled={alertasStock.length === 0} title={alertasStock.length === 0 ? 'No hay medicamentos por reponer' : 'Descargar lista de reposición en PDF'} aria-label="Descargar lista de medicamentos por reponer en PDF"><span aria-hidden="true">↓</span> PDF</button></div><em>medicamentos por reponer</em></div></article>
              </div>
              {errorInventario && <div className="inventory-error" role="alert">{errorInventario}<button type="button" onClick={() => void cargarInventario()}>Reintentar</button></div>}
              {cargandoInventario && <p className="panel-empty">Actualizando datos del inventario...</p>}
              <section className="dashboard-panel inventory-table-panel alerts-stock-table-panel">
                <div className="panel-heading"><div><span className="panel-kicker">Sede principal</span><h2>Stock total de medicamentos</h2></div><span className="inventory-count">{resumenStock.length} productos</span></div>
                <div className="table-scroll"><table><thead><tr><th>Medicamento</th><th>Código</th><th>Tipo</th><th>Laboratorio</th><th>Stock actual</th><th>Stock mínimo</th><th>Estado</th></tr></thead><tbody>
                  {resumenStock.length === 0 ? <tr><td colSpan={7} className="empty-table-cell">No hay medicamentos registrados.</td></tr> : resumenStock.map(({ producto, stockActual, stockMinimo, necesitaReposicion }) => <tr key={producto.id || producto.nombre}><td><strong>{producto.nombre}</strong></td><td>{producto.codigoMedicamento || '—'}</td><td><span className={claseTipoMedicamento(producto.tipoMedicamento)}>{etiquetaTipoMedicamento(producto.tipoMedicamento)}</span></td><td>{producto.laboratorio || '—'}</td><td>{stockActual.toLocaleString('es-PE')} {producto.unidadStock || producto.unidadInventario || 'unidades'}</td><td>{stockMinimo}</td><td><span className={`status-pill ${necesitaReposicion ? 'status-warning' : 'status-ok'}`}>{necesitaReposicion ? 'Reponer' : 'Normal'}</span></td></tr>)}
                </tbody></table></div>
              </section>
              <div className="alerts-detail-grid">
                <section id="alerta-caducidad" className="dashboard-panel alert-detail-panel expiry-alert-panel" aria-label="Ventana de alertas de caducidad">
                  <div className="panel-heading"><div><span className="panel-kicker">Vencimiento</span><h2>Alerta de caducidad</h2></div><span className="alert-section-count expiry-count">{lotesConAlertaCaducidad.length}</span></div>
                  {lotesConAlertaCaducidad.length === 0 ? <p className="panel-empty">No hay lotes vencidos ni próximos a vencer.</p> : <div className="alert-card-list" aria-live="polite" aria-label="Mensajes de caducidad">{lotesConAlertaCaducidad.map((lote) => {
                    const diasRestantes = diasParaVencer(lote.fechaVencimiento || '');
                    const vencido = diasRestantes < 0;
                    return <article className={`detail-alert-card ${vencido ? 'expired-alert-card' : ''}`} key={lote.id || lote.codigoLote}><span className="alert-card-icon expiry-icon">{vencido ? '!' : '◷'}</span><div><strong>{vencido ? 'Medicamento vencido' : 'Caducidad próxima'}: {lote.producto?.nombre || 'Medicamento'}</strong><small>El lote {lote.codigoLote || 'sin código'} {vencido ? 'venció' : 'vence'} el {lote.fechaVencimiento}. Quedan {lote.cantidad ?? 0} unidades.</small></div><span className={`alert-card-status ${vencido ? 'expired-status' : ''}`}>{vencido ? 'Vencido' : diasRestantes === 0 ? 'Vence hoy' : `En ${diasRestantes} días`}</span></article>;
                  })}</div>}
                </section>
                <section id="alerta-stock" className="dashboard-panel alert-detail-panel low-stock-alert-panel" aria-label="Ventana de alertas de stock">
                  <div className="panel-heading"><div><span className="panel-kicker">Reposición</span><h2>Alerta de stock</h2></div><span className="alert-section-count stock-count">{alertasStock.length}</span></div>
                  {alertasStock.length === 0 ? <p className="panel-empty">No hay medicamentos por debajo del stock mínimo.</p> : <div className="alert-card-list" aria-live="polite" aria-label="Mensajes de stock bajo">{alertasStock.map(({ producto, stockActual, stockMinimo }) => <article className="detail-alert-card" key={producto.id || producto.nombre}><span className="alert-card-icon stock-icon">!</span><div><strong>Stock bajo: {producto.nombre}</strong><small>Quedan {stockActual} {producto.unidadStock || producto.unidadInventario || 'unidades'}; el mínimo configurado es {stockMinimo}.</small></div><span className="alert-card-status">Reponer</span></article>)}</div>}
                </section>
              </div>
            </div>
          )}
        </section>

        {activeTab !== 'alerta' && alertasEmergentes.length > 0 && <div className="dashboard-alert-toast-stack" role="region" aria-label="Alertas emergentes" aria-live="polite">{alertasEmergentes.map((alerta) => <article className={`dashboard-alert-toast ${alerta.tipo}-toast`} key={alerta.id}><span className="toast-alert-icon" aria-hidden="true">{alerta.tipo === 'stock' ? '↙' : '⚠'}</span><div className="toast-alert-copy"><strong>{alerta.titulo}</strong><p>{alerta.mensaje}</p></div><div className="toast-alert-actions"><button className="toast-details-button" type="button" onClick={() => abrirDetalleAlerta(alerta.destino, alerta.id)}>Ver detalles</button><button className="toast-dismiss-button" type="button" aria-label={`Descartar ${alerta.titulo}`} title="Descartar alerta" onClick={() => descartarAlerta(alerta.id)}>×</button></div></article>)}</div>}
      </main>
    </div>
  );
};
