import { useState } from 'react';
import { Welcome } from './components/Welcome';
import { Register } from './components/Register';
import { Login } from './components/Login';
import { Dashboard } from './components/Dashboard'; // <-- NUEVO IMPORT CRÍTICO
import { ResetPassword } from './components/ResetPassword';

interface UsuarioAutenticado {
  id: number;
  nombre: string;
  rol: string;
}

function App() {
  // Manejo de enrutamiento nativo por estado local en React
  const [currentPage, setCurrentPage] = useState<'welcome' | 'registrar' | 'ingresar' | 'dashboard' | 'restablecer'>('welcome');
  const [usuarioAutenticado, setUsuarioAutenticado] = useState<UsuarioAutenticado | null>(null);

  // Función de infraestructura para limpiar el JWT y regresar al inicio
  const ejecutarCierreSesion = () => {
    localStorage.removeItem('token_fatifarma');
    setUsuarioAutenticado(null);
    setCurrentPage('welcome');
  };

  return (
    <>
      {currentPage === 'welcome' && <Welcome onNavigate={setCurrentPage} />}
      {currentPage === 'registrar' && <Register onNavigate={setCurrentPage} />}
      {currentPage === 'ingresar' && <Login onNavigate={setCurrentPage} onLoginSuccess={setUsuarioAutenticado} />}
      {currentPage === 'restablecer' && <ResetPassword onNavigate={setCurrentPage} />}
      
      {/* =========================================================================
          REDIRECCIÓN INTEGRADA AL DASHBOARD REAL DE FATIFARMA
          Se inyecta el panel lateral azul responsivo con el lienzo central en blanco
          ========================================================================= */}
      {currentPage === 'dashboard' && (
        <Dashboard
          usuarioId={usuarioAutenticado?.id}
          usuarioAutenticado={usuarioAutenticado?.nombre}
          rolAutenticado={usuarioAutenticado?.rol}
          onLogout={ejecutarCierreSesion}
        />
      )}
    </>
  );
}

export default App;
