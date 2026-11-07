export type FechaVentaApi = string | number[] | undefined | null;

export const normalizarFechaVenta = (fecha: FechaVentaApi): string => {
  if (typeof fecha === 'string') return fecha;
  if (!Array.isArray(fecha) || fecha.length < 3) return '';

  const [anio, mes, dia, hora = 0, minuto = 0, segundo = 0] = fecha;
  if (![anio, mes, dia, hora, minuto, segundo].every(Number.isFinite)) return '';

  const dosDigitos = (valor: number) => String(valor).padStart(2, '0');
  return `${anio}-${dosDigitos(mes)}-${dosDigitos(dia)}T${dosDigitos(hora)}:${dosDigitos(minuto)}:${dosDigitos(segundo)}`;
};
