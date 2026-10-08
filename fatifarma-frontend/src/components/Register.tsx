import React, { useState } from 'react';
import { authService } from '../services/auth';
import '../styles/register.css';

interface RegisterProps {
  onNavigate: (page: 'welcome' | 'registrar' | 'ingresar') => void;
}

export const Register: React.FC<RegisterProps> = ({ onNavigate }) => {
  // Control de transiciones secuenciales (Paso 1 = Formulario, Paso 2 = Perfil asignado)
  const [step, setStep] = useState<number>(1);

  // Estados locales nativos de React vinculados a los inputs
  const [nombre, setNombre] = useState<string>('');
  const [email, setEmail] = useState<string>('');
  const [password, setPassword] = useState<string>('');
  const [confirmarPassword, setConfirmarPassword] = useState<string>('');
  const [passwordVisible, setPasswordVisible] = useState<boolean>(false);
  const [confirmarPasswordVisible, setConfirmarPasswordVisible] = useState<boolean>(false);
  
  // El rol lo impone el servidor: el cliente solo completa sus datos
  const [errorPaso, setErrorPaso] = useState<string>('');
  const [errorRol, setErrorRol] = useState<string>('');
  const [mensajeExito, setMensajeExito] = useState<string>('');
  const [registrando, setRegistrando] = useState<boolean>(false);

  // Validación local perimetral de la primera pantalla
  const manejarSiguientePaso = (e: React.FormEvent) => {
    e.preventDefault();
    setErrorPaso('');

    if (!nombre.trim() || !email.trim()) {
      setErrorPaso('Por favor, complete su nombre y un correo electrónico válido.');
      return;
    }

    // CANDADO DE COMPLEJIDAD REGEX: Entre 7 y 12 caracteres, Mayúscula, Minúscula, Número y Especial
    const regexClave = /^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[^A-Za-z0-9\s])(?=\S+$).{7,12}$/;
    if (!regexClave.test(password)) {
      setErrorPaso('La contraseña debe tener entre 7 y 12 caracteres, incluir una mayúscula, una minúscula, un número y un carácter especial.');
      return;
    }

    if (password !== confirmarPassword) {
      setErrorPaso('Las contraseñas ingresadas no coinciden.');
      return;
    }

    setErrorPaso('');
    setStep(2);
  };

  // Disparo del payload final hacia Spring Boot
const manejarFinalizarRegistro = async (e: React.FormEvent) => {
    e.preventDefault();
    setErrorRol('');

    setRegistrando(true);
    try {
      // El rol no se elige aqui: el servidor lo impone (TECNICA) para que un registro
      // publico no pueda crear cuentas de PROPIETARIO o FARMACEUTICO.
      const payload = {
        nombre: nombre,
        email: email,
        password: password,
        confirmarPassword: confirmarPassword
      };
      
      const respuesta = await authService.registrar(payload);

      setMensajeExito(respuesta.mensaje || '¡Usuario registrado con éxito en SIGIFARM!');
      setErrorRol('');

      setTimeout(() => {
        onNavigate('ingresar');
      }, 2000);

    } catch (err: any) {
      const errorServidor = err.response?.data?.error || err.response?.data?.message ||
        'Error de conexión: El microservicio de seguridad no responde.';
      setErrorRol(errorServidor);
      setMensajeExito('');
    } finally {
      setRegistrando(false);
    }
  };

  return (
    <div className="register-wrapper">
      <div className="register-card">
        
        {/* PASO 1: DATOS PERSONALES Y SEGURIDAD (Login Fatifarma 02) */}
        {step === 1 && (
          <div className="step-container">
            <div className="top-navigation">
              <button type="button" className="btn-back-arrow" onClick={() => onNavigate('welcome')}>
                <span className="arrow">‹</span> volver
              </button>
            </div>

            <div className="register-content">
              <div className="avatar-icon-container">
                <div className="avatar-blue-circle">
                  <svg xmlns="http://w3.org" viewBox="0 0 24 24" fill="currentColor" className="avatar-svg">
                    <path fillRule="evenodd" d="M18.685 19.097A9.723 9.723 0 0 0 21.75 12c0-5.385-4.365-9.75-9.75-9.75S2.25 6.615 2.25 12a9.723 9.723 0 0 0 3.065 7.097A9.716 9.716 0 0 0 12 21.75a9.716 9.716 0 0 0 6.685-2.653Zm-12.54-1.28A8.243 8.243 0 0 1 12 15.75a8.243 8.243 0 0 1 5.855 2.066A8.25 8.25 0 0 1 12 20.25a8.25 8.25 0 0 1-5.855-2.433ZM15.75 9.75a3.75 3.75 0 1 1-7.5 0 3.75 3.75 0 0 1 7.5 0Z" clip-rule="evenodd" />
                  </svg>
                  <div className="plus-badge">+</div>
                </div>
              </div>

              <h2 className="form-title">Crear cuenta</h2>
              <p className="form-subtitle">Complete tu datos personales para continuar.</p>

              <form
                onSubmit={manejarSiguientePaso}
                onChange={() => {
                  if (errorPaso) setErrorPaso('');
                }}
              >
                <div className="input-field-box">
                  <span className="field-icon">👤</span>
                  <input type="text" placeholder="Nombre completo" value={nombre} onChange={(e) => setNombre(e.target.value)} className="custom-input" required />
                </div>

                <div className="input-field-box">
                  <span className="field-icon">✉️</span>
                  <input type="email" placeholder="Correo electrònico" value={email} onChange={(e) => setEmail(e.target.value)} className="custom-input" required />
                </div>

                <div className="input-field-box">
                    <span className="field-icon">🔒</span>
                    <input 
                      type={passwordVisible ? 'text' : 'password'} 
                      placeholder="Contraseña" 
                      value={password} 
                      onChange={(e) => setPassword(e.target.value)}
                      className="custom-input" 
                      minLength={7}
                      maxLength={12}
                      required
                    />
                    <button
                      type="button"
                      className="password-toggle"
                      aria-label={passwordVisible ? 'Ocultar contraseña' : 'Mostrar contraseña'}
                      title={passwordVisible ? 'Ocultar contraseña' : 'Mostrar contraseña'}
                      onClick={() => setPasswordVisible(!passwordVisible)}
                    >
                      <svg viewBox="0 0 24 24" aria-hidden="true" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                        <path d="M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12Z" />
                        <circle cx="12" cy="12" r="3" />
                        {passwordVisible && <path d="m3 3 18 18" />}
                      </svg>
                    </button>
                </div>

                <div className="input-field-box">
                    <span className="field-icon">🔒</span>
                    <input 
                      type={confirmarPasswordVisible ? 'text' : 'password'} 
                      placeholder="Confirmar contraseña" 
                      value={confirmarPassword} 
                      onChange={(e) => setConfirmarPassword(e.target.value)}
                      className="custom-input" 
                      minLength={7}
                      maxLength={12}
                      required 
                    />
                    <button
                      type="button"
                      className="password-toggle"
                      aria-label={confirmarPasswordVisible ? 'Ocultar contraseña' : 'Mostrar contraseña'}
                      title={confirmarPasswordVisible ? 'Ocultar contraseña' : 'Mostrar contraseña'}
                      onClick={() => setConfirmarPasswordVisible(!confirmarPasswordVisible)}
                    >
                      <svg viewBox="0 0 24 24" aria-hidden="true" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                        <path d="M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12Z" />
                        <circle cx="12" cy="12" r="3" />
                        {confirmarPasswordVisible && <path d="m3 3 18 18" />}
                      </svg>
                    </button>
                </div>

                {errorPaso && <div className="validation-alert-text">⚠️ {errorPaso}</div>}

                <button type="submit" className="btn-submit-blue">Siguiente</button>
              </form>
            </div>
          </div>
        )}

        {/* PASO 2: ASIGNACIÓN DE ROLES CONTRACTUALES (Login Fatifarma 07) */}
        {step === 2 && (
          <div className="step-container">
            <div className="top-navigation">
              <button type="button" className="btn-back-arrow" onClick={() => { setErrorRol(''); setStep(1); }}>
                <span className="arrow">‹</span> Atrás
              </button>
            </div>

            <div className="register-content">
              <div className="avatar-icon-container">
                <div className="avatar-blue-circle">
                  <svg xmlns="http://w3.org" viewBox="0 0 24 24" fill="currentColor" className="avatar-svg">
                    <path fill-rule="evenodd" d="M12 2.25c-5.385 0-9.75 4.365-9.75 9.75s4.365 9.75 9.75 9.75 9.75-4.365 9.75-9.75S17.385 2.25 12 2.25Zm4.28 10.28a.75.75 0 0 0 0-1.06l-3-3a.75.75 0 1 0-1.06 1.06l1.72 1.72H8.25a.75.75 0 0 0 0 1.5h5.69l-1.72 1.72a.75.75 0 1 0 1.06 1.06l3-3Z" />
                  </svg>
                </div>
              </div>

<h2 className="form-title">Perfil de la cuenta</h2>
                <p className="form-subtitle">Todo registro nace como Técnica en Farmacia. El propietario puede elevar tu perfil desde el sistema.</p>

                <form onSubmit={manejarFinalizarRegistro}>
                  <div className="role-cards-stack">

                    {/* El rol no lo elige el cliente: el servidor impone el minimo permiso (TECNICA) */}
                    <label className="role-card-label">
                      <input type="radio" name="rol" checked readOnly />
                      <div className="role-card-inner">
                        <span className="role-icon">💊</span>
                        <div className="role-description">
                          <strong>Técnica en Farmacia</strong>
                          <span>Operación en caja registradora y despacho de ventas estándar.</span>
                        </div>
                      </div>
                    </label>
                  </div>

                {errorRol && <div className="validation-alert-text">⚠️ {errorRol}</div>}
                {mensajeExito && <div className="success-alert-text">✅ {mensajeExito}</div>}
                <button type="submit" className="btn-submit-blue" disabled={registrando}>
                  {registrando ? 'Registrando...' : 'Finalizar Registro'}
                </button>
              </form>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};
