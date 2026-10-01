import axios from 'axios';

// CORREGIDO: Ruta relativa limpia. Vite se encargará de redirigirla al puerto 8080 en caliente
const API_URL = '/api/auth';

export const authService = {
  registrar: async (payload: any) => {
    const response = await axios.post(`${API_URL}/registrar`, payload);
    return response.data;
  },

  login: async (credenciales: any) => {
    const response = await axios.post(`${API_URL}/login`, credenciales);
    return response.data;
  },

  solicitarRecuperacionClave: async (email: string) => {
    const response = await axios.post(`${API_URL}/recuperar`, { email });
    return response.data;
  },

  restablecerClave: async (payload: {
    email: string;
    codigoVerificacion: string;
    nuevaPassword: string;
  }) => {
    const response = await axios.post(`${API_URL}/restablecer-clave`, payload);
    return response.data;
  }
};
