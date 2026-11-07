import React, { useState } from 'react';
import { authService } from '../services/auth';
import '../styles/login.css';

interface ResetPasswordProps {
  onNavigate: (page: 'ingresar' | 'welcome') => void;
}

type ResetStep = 'request' | 'reset' | 'complete';

export const ResetPassword: React.FC<ResetPasswordProps> = ({ onNavigate }) => {
  const [step, setStep] = useState<ResetStep>('request');
  const [email, setEmail] = useState('');
  const [codigoVerificacion, setCodigoVerificacion] = useState('');
  const [nuevaPassword, setNuevaPassword] = useState('');
  const [confirmarPassword, setConfirmarPassword] = useState('');
  const [codigoDePrueba, setCodigoDePrueba] = useState(false);
  const [error, setError] = useState('');
  const [mensaje, setMensaje] = useState('');
  const [enProceso, setEnProceso] = useState(false);

  const manejarSolicitudCodigo = async (event: React.FormEvent) => {
    event.preventDefault();
    setError('');
    setMensaje('');
    setEnProceso(true);

    try {
      const respuesta = await authService.solicitarRecuperacionClave(email.trim());
      const codigoAuditoria = respuesta.codigo_auditoria;
      if (import.meta.env.DEV && typeof codigoAuditoria === 'string') {
        setCodigoVerificacion(codigoAuditoria);
        setCodigoDePrueba(true);
      } else {
        setCodigoVerificacion('');
        setCodigoDePrueba(false);
      }
      setMensaje(respuesta.mensaje || 'Solicitud procesada. Revisa tu correo.');
      setStep('reset');
    } catch (err: any) {
      setError(err.response?.data?.error || err.response?.data?.message ||
        'No fue posible enviar el código. Verifica el servicio de seguridad y notificaciones.');
    } finally {
      setEnProceso(false);
    }
  };

  const manejarRestablecimiento = async (event: React.FormEvent) => {
    event.preventDefault();
    setError('');
    setMensaje('');

    const regexClave = /^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[^A-Za-z0-9\s])(?=\S+$).{7,12}$/;
    if (!regexClave.test(nuevaPassword)) {
      setError('La contraseña debe tener entre 7 y 12 caracteres, incluir mayúscula, minúscula, número y carácter especial.');
      return;
    }

    if (nuevaPassword !== confirmarPassword) {
      setError('Las contraseñas ingresadas no coinciden.');
      return;
    }

    setEnProceso(true);
    try {
      const respuesta = await authService.restablecerClave({
        email: email.trim(),
        codigoVerificacion: codigoVerificacion.trim(),
        nuevaPassword
      });
      setMensaje(respuesta.mensaje || 'Contraseña actualizada correctamente.');
      setStep('complete');
    } catch (err: any) {
      const errorServidor = err.response?.data?.error || err.response?.data?.message ||
        (err.response?.status === 403
          ? 'Spring Security bloqueó el cambio de contraseña (403). Habilita /api/auth/restablecer-clave como ruta pública.'
          : err.response?.status === 404
            ? 'El backend aún no implementa /api/auth/restablecer-clave (404).'
            : 'No fue posible restablecer la contraseña. Verifica el código y el servicio.');
      setError(errorServidor);
    } finally {
      setEnProceso(false);
    }
  };

  return (
    <div className="login-wrapper">
      <div className="login-card">
        <div className="top-navigation">
          <button type="button" className="btn-back-arrow" onClick={() => onNavigate('ingresar')}>
            <span className="arrow">‹</span> volver al inicio de sesión
          </button>
        </div>

        <div className="login-content">
          {step === 'request' && (
            <>
              <h2 className="form-title">Recuperar contraseña</h2>
              <p className="form-subtitle">Solicita un código para definir una nueva contraseña.</p>
              <form onSubmit={manejarSolicitudCodigo}>
                <div className="input-field-box">
                  <span className="field-icon">✉️</span>
                  <input
                    type="email"
                    placeholder="Correo electrónico"
                    value={email}
                    onChange={(event) => setEmail(event.target.value)}
                    className="custom-input"
                    autoComplete="email"
                    required
                  />
                </div>
                {error && <div className="validation-alert-text">⚠️ {error}</div>}
                <button type="submit" className="btn-submit-blue" disabled={enProceso}>
                  {enProceso ? 'Enviando código...' : 'Enviar código'}
                </button>
              </form>
            </>
          )}

          {step === 'reset' && (
            <>
              <h2 className="form-title">Definir nueva contraseña</h2>
              <p className="form-subtitle">Ingresa el código recibido y establece una clave nueva.</p>
              {mensaje && <div className="success-alert-text">✔ {mensaje}</div>}
              {codigoDePrueba && (
                <div className="success-alert-text">Código cargado automáticamente solo para desarrollo local.</div>
              )}
              <form onSubmit={manejarRestablecimiento}>
                <div className="input-field-box">
                  <span className="field-icon">✉️</span>
                  <input type="email" value={email} className="custom-input" readOnly aria-label="Correo electrónico" />
                </div>
                <div className="input-field-box">
                  <span className="field-icon">#</span>
                  <input
                    type="text"
                    placeholder="Código de verificación"
                    value={codigoVerificacion}
                    onChange={(event) => setCodigoVerificacion(event.target.value)}
                    className="custom-input"
                    autoComplete="one-time-code"
                    required
                  />
                </div>
                <div className="input-field-box">
                  <span className="field-icon">🔒</span>
                  <input
                    type="password"
                    placeholder="Nueva contraseña"
                    value={nuevaPassword}
                    onChange={(event) => setNuevaPassword(event.target.value)}
                    className="custom-input"
                    minLength={7}
                    maxLength={12}
                    autoComplete="new-password"
                    required
                  />
                </div>
                <div className="input-field-box">
                  <span className="field-icon">🔒</span>
                  <input
                    type="password"
                    placeholder="Confirmar nueva contraseña"
                    value={confirmarPassword}
                    onChange={(event) => setConfirmarPassword(event.target.value)}
                    className="custom-input"
                    minLength={7}
                    maxLength={12}
                    autoComplete="new-password"
                    required
                  />
                </div>
                {error && <div className="validation-alert-text">⚠️ {error}</div>}
                <button type="submit" className="btn-submit-blue" disabled={enProceso}>
                  {enProceso ? 'Actualizando...' : 'Cambiar contraseña'}
                </button>
              </form>
            </>
          )}

          {step === 'complete' && (
            <>
              <h2 className="form-title">Contraseña actualizada</h2>
              <p className="form-subtitle">Ya puedes ingresar con tu nueva contraseña.</p>
              {mensaje && <div className="success-alert-text">✔ {mensaje}</div>}
              <button type="button" className="btn-submit-blue" onClick={() => onNavigate('ingresar')}>
                Ir al inicio de sesión
              </button>
            </>
          )}
        </div>
      </div>
    </div>
  );
};