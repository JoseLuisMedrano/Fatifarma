import React, { useState } from 'react';
import { authService } from '../services/auth';
import '../styles/register.css';

interface RegisterProps {
  onNavigate: (page: 'welcome' | 'registrar' | 'ingresar') => void;
}

export const Register: React.FC<RegisterProps> = ({ onNavigate }) => {
  // Control de transiciones secuenciales (Paso 1 = Formulario, Paso 2 = Selección de Perfil)
  const [step, setStep] = useState<number>(1);

  // Estados locales nativos de React vinculados a los inputs
  const [nombre, setNombre] = useState<string>('');
  const [email, setEmail] = useState<string>('');
  const [password, setPassword] = useState<string>('');
  const [confirmarPassword, setConfirmarPassword] = useState<string>('');
  
  // CORREGIDO: Ahora el estado 'rol' almacena el ID numérico (PK de la tabla rol) como pide tu base de datos
  const [rolId, setRolId] = useState<number | null>(null);

  // Estados para pintar las alertas informativas en la tarjeta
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

    if (!rolId) {
      setErrorRol('Debe seleccionar obligatoriamente un rol relacional para finalizar.');
      return;
    }

    setRegistrando(true);
    try {
      // =========================================================================
      // SOLUCCIÓN DEFINITIVA: MAPEO POR LLAVE PRIMARIA (RELACIÓN DE TABLAS)
      // Estructuramos el rol enviando el ID para que JPA/Hibernate haga el mapeo 
      // relacional directo con la tabla 'rol' de tu base de datos MySQL.
      // =========================================================================
      const payload = { 
        nombre: nombre, 
        email: email, 
        password: password, 
        confirmarPassword: confirmarPassword,
        // Si tu backend mapea el objeto rol completo: send como objeto { id: rolId }
        // Si tu backend mapea solo el campo ID plano: send como rolId o rol: rolId
        // Lo mandamos como objeto anidado estándar que es como Spring Boot asocia relaciones @ManyToOne:
        rol: { 
          id: rolId 
        }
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

              <form onSubmit={manejarSiguientePaso}>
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
                      type="password" 
                      placeholder="Contraseña" 
                      value={password} 
                      onChange={(e) => setPassword(e.target.value)}
                      className="custom-input" 
                      minLength={7}
                      maxLength={12}
                      required
                    />
                </div>

                <div className="input-field-box">
                    <span className="field-icon">🔒</span>
                    <input 
                      type="password" 
                      placeholder="Confirmar contraseña" 
                      value={confirmarPassword} 
                      onChange={(e) => setConfirmarPassword(e.target.value)}
                      className="custom-input" 
                      minLength={7}
                      maxLength={12}
                      required 
                    />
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

              <h2 className="form-title">Asignar Perfil</h2>
              <p className="form-subtitle">Selecciona tu rol asignado dentro de la botica.</p>

              <form onSubmit={manejarFinalizarRegistro}>
                <div className="role-cards-stack">
                  
                  {/* Opción 1: Propietaria -> Mapeado al ID 1 de tu tabla rol */}
                  <label className="role-card-label">
                    <input type="radio" name="rol" checked={rolId === 1} onChange={() => { setRolId(1); setErrorRol(''); }} />
                    <div className="role-card-inner">
                      <span className="role-icon">👑</span>
                      <div className="role-description">
                        <strong>Propietaria</strong>
                        <span>Acceso global a ventas, inventario y reportes financieros.</span>
                      </div>
                    </div>
                  </label>

                  {/* Opción 2: Química Farmacéutica -> Mapeado al ID 2 de tu tabla rol */}
                  <label className="role-card-label">
                    <input type="radio" name="rol" checked={rolId === 2} onChange={() => { setRolId(2); setErrorRol(''); }} />
                    <div className="role-card-inner">
                      <span className="role-icon">⚕️</span>
                      <div className="role-description">
                        <strong>Química Farmacéutica</strong>
                        <span>Validación técnica de recetas médicas y control de stock fiscalizado.</span>
                      </div>
                    </div>
                  </label>

                  {/* Opción 3: Técnica en Farmacia -> Mapeado al ID 3 de tu tabla rol */}
                  <label className="role-card-label">
                    <input type="radio" name="rol" checked={rolId === 3} onChange={() => { setRolId(3); setErrorRol(''); }} />
                    <div className="role-card-inner">
                      <span className="role-icon">💊</span>
                      <div className="role-description">
                        <strong>Técnica en Farmacia</strong>
                        <span>Operación rápida en caja registradora y despacho de ventas estándar.</span>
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
