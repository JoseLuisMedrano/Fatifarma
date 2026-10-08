import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import axios from 'axios'
import './index.css'
import App from './App.tsx'

// La sesion viaja en una cookie HttpOnly: hay que enviar credenciales tambien
// cuando el API queda en un origen distinto al del frontend.
axios.defaults.withCredentials = true

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <App />
  </StrictMode>,
)
