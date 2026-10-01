import React from 'react';
import '../styles/welcome.css';

interface WelcomeProps {
  onNavigate: (page: 'welcome' | 'registrar' | 'ingresar') => void;
}

export const Welcome: React.FC<WelcomeProps> = ({ onNavigate }) => {
  return (
    <div className="welcome-wrapper">
      <div className="welcome-card">
        
        {/* PANEL IZQUIERDO: Fondo Azul de Marca e Identidad */}
        <div className="brand-sidebar">
          <div className="logo-container">
            <img 
              src="/logo.png" 
              alt="Logo Botica Fatifarma" 
              className="brand-logo" 
              onError={(e) => {
                e.currentTarget.style.display = 'none';
                const backup = document.getElementById('logo-backup');
                if (backup) backup.style.display = 'block';
              }}
            />
            
            <div id="logo-backup" style={{ display: 'none' }}>
              <span className="backup-tag">BOTICA</span>
              <h1 className="backup-title">Fatifarma</h1>
            </div>
          </div>
          
          <div className="brand-body">
            <p className="brand-slogan">Bienvenido al sistema de gestión de inventario</p>
            <p className="brand-subtext">Control de ventas, stock y alertas de medicamentos de manera rápida y segura.</p>
          </div>

          <div className="brand-footer">
            <div className="inventory-icon-box">
              <span className="box-icon">📦</span>
            </div>
          </div>
        </div>

        {/* PANEL DERECHO: Selector Blanco de Acciones */}
        <div className="action-panel">
          <div className="action-header">
            <h2 className="action-title">¿Qué deseas hacer?</h2>
            <p className="action-subtitle">Selecciona la operación que vas a realizar para continuar.</p>
          </div>

          <div className="buttons-stack">
            <button className="btn-action" onClick={() => onNavigate('registrar')}>
              <div className="btn-content">
                <span className="btn-icon">👤</span>
                <div className="btn-text">
                  <strong>Registrar una nueva cuenta</strong>
                  <span>Crear un nuevo perfil de empleado</span>
                </div>
              </div>
              <span className="arrow-indicator">➔</span>
            </button>

            <button className="btn-action" onClick={() => onNavigate('ingresar')}>
              <div className="btn-content">
                <span className="btn-icon">🔑</span>
                <div className="btn-text">
                  <strong>Iniciar sesión</strong>
                  <span>Ingresar al sistema con tus credenciales</span>
                </div>
              </div>
              <span className="arrow-indicator">➔</span>
            </button>
          </div>
        </div>

      </div>
    </div>
  );
};
