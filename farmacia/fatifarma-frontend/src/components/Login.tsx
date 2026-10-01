import React, { useState } from 'react';
import { authService } from '../services/auth';
import '../styles/login.css';

interface LoginProps {
  onNavigate: (page: 'welcome' | 'registrar' | 'ingresar' | 'dashboard' | 'restablecer') => void;
  onLoginSuccess: (usuario: { id: number; nombre: string; rol: string }) => void;
}

export const Login: React.FC<LoginProps> = ({ onNavigate, onLoginSuccess }) => {
  const [email, setEmail] = useState<string>('');
  const [password, setPassword] = useState<string>('');
  
  // Estados para controlar las alertas en pantalla
  const [errorLogin, setErrorLogin] = useState<string>('');
  const [mensajeExito, setMensajeExito] = useState<string>('');

  const manejarLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorLogin('');
    setMensajeExito('');

    if (!email.trim() || !password.trim()) {
      setErrorLogin('Por favor, complete todos los campos requeridos.');
      return;
    }

    try {
      const credenciales = { email, password };
      
      // Disparamos la petición HTTP POST real cruzando el Proxy de Vite hacia Spring Boot (HU02)
      const respuesta = await authService.login(credenciales);

      // Si el backend valida con éxito, nos devolverá el JSON con token + datos del usuario
      if (respuesta && respuesta.token) {
        const usuario = respuesta.usuario || respuesta.user || {};
        const rolCrudo = usuario.rol || usuario.role ||
          (String(respuesta.token).split('.').length >= 3 ? String(respuesta.token).split('.')[2].replace(/^ROLE_/, '') : 'USUARIO');
        const rol = String(rolCrudo).toUpperCase();

        // Guardamos el Bearer Token JWT de forma segura en el navegador para futuras peticiones protegidas
        localStorage.setItem('token_fatifarma', respuesta.token);
        onLoginSuccess({
          id: Number(usuario.id),
          nombre: usuario.nombre || usuario.name || email,
          rol: rol || 'USUARIO'
        });
        
        setMensajeExito('¡Autenticación exitosa! Ingresando al panel de control de SIGIFARM...');
        
        // =========================================================================
        // CORREGIDO: Redirección reactiva por estado para cargar tu nuevo Dashboard
        // sin romper el flujo de la aplicación con refrescos estáticos
        // =========================================================================
        setTimeout(() => {
          onNavigate('dashboard'); 
        }, 2000);
      }

    } catch (err: any) {
      // CAPTURA DE EXCEPCIONES EN CALIENTE DESDE SPRING BOOT:
      const errorServidor = err.response?.data?.error || err.response?.data?.message ||
        'Credenciales inválidas. Verifique su correo o contraseña.';
      setErrorLogin(errorServidor);
      setMensajeExito('');
    }
  };

  return (
    <div className="login-wrapper">
      <div className="login-card">
        
        {/* Botón Volver superior izquierdo idéntico a tu patrón estético */}
        <div className="top-navigation">
          <button type="button" className="btn-back-arrow" onClick={() => onNavigate('welcome')}>
            <span className="arrow">‹</span> volver
          </button>
        </div>

        <div className="login-content">
          {/* Ícono de Candado de Seguridad Superior */}
          <div className="avatar-icon-container">
            <div className="avatar-blue-circle">
              {/* CORREGIDO: Namespace XMLNS restaurado al estándar oficial de la W3C para evitar colapsos visuales */}
              <svg xmlns="http://w3.org" viewBox="0 0 24 24" fill="currentColor" className="avatar-svg">
                <path fillRule="evenodd" d="M12 1.5a5.25 5.25 0 0 0-5.25 5.25v3a3 3 0 0 0-3 3v6.75a3 3 0 0 0 3 3h10.5a3 3 0 0 0 3-3v-6.75a3 3 0 0 0-3-3v-3c0-2.9-2.35-5.25-5.25-5.25Zm3.75 8.25v-3a3.75 3.75 0 1 0-7.5 0v3h7.5Z" clip-rule="evenodd" />
              </svg>
            </div>
          </div>

          <h2 className="form-title">Iniciar sesión</h2>
          <p className="form-subtitle">Ingresa tus credenciales autorizadas para acceder al sistema.</p>

          <form onSubmit={manejarLogin}>
            {/* Campo: Correo Electrónico */}
            <div className="input-field-box">
              <span className="field-icon">✉️</span>
              <input 
                type="email" 
                placeholder="Correo electrónico" 
                value={email} 
                onChange={(e) => setEmail(e.target.value)} 
                className="custom-input" 
                required 
              />
            </div>

            <div className="input-field-box">
              <span className="field-icon">🔒</span>
              <input
                type="password"
                placeholder="Contraseña"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                className="custom-input"
                required
              />
            </div>

            {/* Zona de renderizado de notificaciones en tiempo real */}
            {errorLogin && <div className="validation-alert-text">⚠️ {errorLogin}</div>}
            {mensajeExito && <div className="success-alert-text">✔ {mensajeExito}</div>}

            {/* Botón Ingresar grande azul */}
            <button type="submit" className="btn-submit-blue">
              Ingresar al Sistema
            </button>
          </form>

          <button
            type="button"
            className="login-link-button"
            onClick={() => onNavigate('restablecer')}
          >
            ¿Olvidaste tu contraseña?
          </button>
        </div>

      </div>
    </div>
  );
};
