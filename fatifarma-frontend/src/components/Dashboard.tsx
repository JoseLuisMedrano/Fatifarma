import React, { useState } from 'react';
import '../styles/dashboard.css';

interface DashboardProps {
  usuarioAutenticado?: string;
  rolAutenticado?: string;
  onLogout: () => void;
}

export const Dashboard: React.FC<DashboardProps> = ({ 
  usuarioAutenticado = 'Usuario', 
  rolAutenticado = 'Usuario',
  onLogout 
}) => {
  const rolRecibido = rolAutenticado.trim().toUpperCase().replace(/^ROLE_/, '');
  const rol = rolRecibido === 'PROPIETARIO' ? 'PROPIETARIA' : rolRecibido;
  const esPropietaria = rol === 'PROPIETARIA';
  const puedeVender = rol === 'PROPIETARIA' || rol === 'TECNICA';
  const puedeVerReportes = rol === 'PROPIETARIA' || rol === 'FARMACEUTICA';
  const puedeVerAlertas = rol === 'PROPIETARIA' || rol === 'FARMACEUTICA';

  // Estado para controlar la pestaña activa en el menú lateral responsive
  const [activeTab, setActiveTab] = useState<string>('inicio');
  const [menuOpen, setMenuOpen] = useState<boolean>(false);

  return (
    <div className="dashboard-container">
      
      {/* 📱 BOTÓN DE MENÚ HAMBURGUESA (Solo visible en celulares y tablets) */}
      <button className="menu-toggle-btn" onClick={() => setMenuOpen(!menuOpen)}>
        {menuOpen ? '✕ Ocultar Menú' : '☰ Mostrar Menú'}
      </button>

      {/* 🧭 PANEL LATERAL IZQUIERDO RESPONSIVE */}
      <aside className={`sidebar-panel ${menuOpen ? 'menu-expanded' : ''}`}>
        <div className="sidebar-header">
          <img src="/logo.png" alt="Botica Fatifarma" className="sidebar-logo" />
          <p className="sidebar-slogan">La Botica que cuida tu salud</p>
        </div>

        <nav className="sidebar-menu-nav">
          <button className={`menu-nav-item ${activeTab === 'inicio' ? 'active-tab' : ''}`} onClick={() => { setActiveTab('inicio'); setMenuOpen(false); }}>
            <span className="item-icon">🏠</span> Inicio
          </button>
          
          {(esPropietaria || rol === 'FARMACEUTICA' || rol === 'TECNICA') && (
            <button className={`menu-nav-item ${activeTab === 'inventario' ? 'active-tab' : ''}`} onClick={() => { setActiveTab('inventario'); setMenuOpen(false); }}>
              <span className="item-icon">💊</span> Inventario
            </button>
          )}
          
          {puedeVender && (
            <button className={`menu-nav-item ${activeTab === 'venta' ? 'active-tab' : ''}`} onClick={() => { setActiveTab('venta'); setMenuOpen(false); }}>
              <span className="item-icon">📊</span> Venta
            </button>
          )}
          
          {puedeVerReportes && (
            <button className={`menu-nav-item ${activeTab === 'reporte' ? 'active-tab' : ''}`} onClick={() => { setActiveTab('reporte'); setMenuOpen(false); }}>
              <span className="item-icon">📋</span> Reporte
            </button>
          )}
          
          {puedeVerAlertas && (
            <button className={`menu-nav-item ${activeTab === 'alerta' ? 'active-tab' : ''}`} onClick={() => { setActiveTab('alerta'); setMenuOpen(false); }}>
              <span className="item-icon">🔔</span> Alerta
            </button>
          )}
        </nav>

        <div className="sidebar-footer-box">
          <button className="btn-logout-danger" onClick={onLogout}>
            🚪 Cerrar Sesión
          </button>
        </div>
      </aside>

      {/* 🖥️ ÁREA DE TRABAJO PRINCIPAL DERECHA */}
      <main className="main-work-space">
        
        {/* 🗄️ PARTE SUPERIOR: CABECERA DE USUARIO */}
        <header className="dashboard-top-header">
          <div className="user-greeting-box">
            <span className="greeting-text">Bienvenido de nuevo</span>
            <h1 className="user-name-title">{usuarioAutenticado}</h1>
          </div>

          <div className="user-profile-badge">
            <div className="profile-text-info">
              <span className="profile-role-tag">{rolAutenticado}</span>
            </div>
            <div className="profile-avatar-circle">👤</div>
          </div>
        </header>

        {/* 🎛️ CONTENEDOR CENTRAL MODULAR (SALIDA EN BLANCO PARA INICIO) */}
        <section className="dashboard-center-content">
          {activeTab === 'inicio' && (
            <div className="workspace-blank-canvas">
              {/* EXCELENTE: Este espacio se renderiza en blanco y limpio como lo solicitaste */}
              <div className="canvas-placeholder-message">
                <h3>Área de Trabajo - Panel de Inicio</h3>
                <p>Las tarjetas de Stock Total, Productos por Lote, Vencimientos y Resúmenes de Ventas se acoplarán aquí de forma modular por red.</p>
              </div>
            </div>
          )}

          {activeTab === 'inventario' && (
            <div className="workspace-blank-canvas">
              <h2>Módulo de Inventario</h2>
              <p>Contenido del almacén de medicamentos en desarrollo...</p>
            </div>
          )}

          {activeTab === 'venta' && (
            <div className="workspace-blank-canvas">
              <h2>Módulo de Ventas en Caja</h2>
              <p>Procesamiento de boletas y recetas médicas en desarrollo...</p>
            </div>
          )}

          {activeTab === 'reporte' && (
            <div className="workspace-blank-canvas">
              <h2>Módulo de Reportes Financieros</h2>
              <p>Gráficas y balances contables en desarrollo...</p>
            </div>
          )}

          {activeTab === 'alerta' && (
            <div className="workspace-blank-canvas">
              <h2>Módulo de Alertas Críticas</h2>
              <p>Notificaciones de stock mínimo e intercepciones de fraude en desarrollo...</p>
            </div>
          )}
        </section>

      </main>
    </div>
  );
};
