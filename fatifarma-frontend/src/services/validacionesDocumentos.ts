const pesosRuc = [5, 4, 3, 2, 7, 6, 5, 4, 3, 2];

export const esDniValido = (numero: string) => /^[0-9]{8}$/.test(numero);

export const esRucValido = (numero: string) => {
  if (!/^(10|15|17|20)[0-9]{9}$/.test(numero)) return false;
  const suma = pesosRuc.reduce((total, peso, indice) => (
    total + Number(numero[indice]) * peso
  ), 0);
  let digitoVerificador = (11 - (suma % 11)) % 11;
  if (digitoVerificador === 10) digitoVerificador = 0;
  return Number(numero[10]) === digitoVerificador;
};

export const esCarnetExtranjeriaValido = (numero: string) => /^[A-Za-z0-9]{9,12}$/.test(numero);
