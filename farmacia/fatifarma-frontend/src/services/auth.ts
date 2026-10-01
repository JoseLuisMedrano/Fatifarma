import axios from 'axios';

const API_URL = '/api/v1/auth';

export const authService = {
  registrar: async (payload: any) => {
    const response = await axios.post(`${API_URL}/register`, payload);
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
    const response = await axios.post(`${API_URL}/reset-password`, payload);
    return response.data;
  }
};
