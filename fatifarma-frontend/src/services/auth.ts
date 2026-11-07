import axios from 'axios';

const API_URL = '/api/v1/auth';

// La credencial viaja en cookie HttpOnly: el token nunca es accesible a JavaScript.
// withCredentials permite que la cookie llegue al backend incluso si el API queda
// en un origen distinto al del frontend.
const http = axios.create({ withCredentials: true });

export const authService = {
  registrar: async (payload: any) => {
    const response = await http.post(`${API_URL}/register`, payload);
    return response.data;
  },

  login: async (credenciales: any) => {
    const response = await http.post(`${API_URL}/login`, credenciales);
    return response.data;
  },

  logout: async () => {
    try {
      await http.post(`${API_URL}/logout`);
    } catch {
      // Si el servidor no responde, el estado local se limpia igualmente
    }
  },

  solicitarRecuperacionClave: async (email: string) => {
    const response = await http.post(`${API_URL}/recuperar`, { email });
    return response.data;
  },

  restablecerClave: async (payload: {
    email: string;
    codigoVerificacion: string;
    nuevaPassword: string;
  }) => {
    const response = await http.post(`${API_URL}/reset-password`, payload);
    return response.data;
  }
};