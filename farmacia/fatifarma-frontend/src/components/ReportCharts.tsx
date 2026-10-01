import {
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis
} from 'recharts';

interface SalesChartPoint {
  etiqueta: string;
  ventas: number;
  unidades: number;
  ingresos: number;
}

interface StockChartPoint {
  sucursal: string;
  stock: number;
}

interface ReportChartsProps {
  type: 'sales' | 'stock';
  loading: boolean;
  empty: boolean;
  salesData: SalesChartPoint[];
  stockData: StockChartPoint[];
}

const formatCurrency = (amount: number) => new Intl.NumberFormat('es-PE', {
  style: 'currency',
  currency: 'PEN'
}).format(amount);

export const ReportCharts = ({ type, loading, empty, salesData, stockData }: ReportChartsProps) => {
  if (loading) return <p className="report-empty-state">Cargando datos del reporte…</p>;
  if (empty) {
    return <p className="report-empty-state">
      {type === 'sales' ? 'No hay ventas en este rango de fechas.' : 'No hay sucursales disponibles.'}
    </p>;
  }

  if (type === 'sales') {
    return (
      <div className="report-chart-canvas">
        <ResponsiveContainer width="100%" height="100%">
          <BarChart data={salesData} margin={{ top: 12, right: 12, left: 8, bottom: 4 }}>
            <CartesianGrid stroke="#e5ecef" vertical={false} />
            <XAxis dataKey="etiqueta" tick={{ fill: '#5b7483', fontSize: 10 }} axisLine={{ stroke: '#cbd8de' }} tickLine={false} />
            <YAxis tick={{ fill: '#5b7483', fontSize: 10 }} axisLine={false} tickLine={false} />
            <Tooltip formatter={(value) => formatCurrency(Number(value))} />
            <Bar dataKey="ingresos" name="Ingresos" fill="#1686c4" radius={[3, 3, 0, 0]} maxBarSize={42} />
          </BarChart>
        </ResponsiveContainer>
      </div>
    );
  }

  return (
    <div className="report-chart-canvas">
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={stockData} margin={{ top: 12, right: 12, left: 8, bottom: 4 }}>
          <CartesianGrid stroke="#e5ecef" vertical={false} />
          <XAxis dataKey="sucursal" tick={{ fill: '#5b7483', fontSize: 10 }} axisLine={{ stroke: '#cbd8de' }} tickLine={false} />
          <YAxis tick={{ fill: '#5b7483', fontSize: 10 }} axisLine={false} tickLine={false} allowDecimals={false} />
          <Tooltip />
          <Bar dataKey="stock" name="Unidades disponibles" fill="#54abc3" radius={[3, 3, 0, 0]} maxBarSize={56} />
        </BarChart>
      </ResponsiveContainer>
    </div>
  );
};

export default ReportCharts;