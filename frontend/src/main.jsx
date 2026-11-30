import React from 'react'
import ReactDOM from 'react-dom/client'
import { BrowserRouter } from 'react-router-dom'

import 'bootstrap/dist/css/bootstrap.min.css'
import 'bootstrap/dist/js/bootstrap.bundle.min.js'
import './styles/estilos.css'

import App from './App.jsx'
import { inicializar } from './data/db.js'
import { API_URL } from './data/api.js'
import { restaurarSesion } from './context/AuthContext.jsx'

const raiz = ReactDOM.createRoot(document.getElementById('root'))

// Mensaje mientras se cargan los datos, o si la API (backend Spring Boot) no responde
function Aviso({ titulo, children }) {
  return (
    <div className="container py-5 text-center">
      <h1 className="h4 text-light">{titulo}</h1>
      {children}
    </div>
  )
}

raiz.render(<Aviso titulo="Cargando PixelVault…" />)

// Primero se confirma la sesión guardada (si hay token), luego se piden los datos que ese usuario puede ver,
// y recién entonces se muestra la tienda
restaurarSesion()
  .then(inicializar)
  .then(() => {
    raiz.render(
      <React.StrictMode>
        <BrowserRouter>
          <App />
        </BrowserRouter>
      </React.StrictMode>
    )
  })
  .catch((error) => {
    console.error(error)
    raiz.render(
      <Aviso titulo="No se pudo conectar con la API">
        <p className="text-secondary">
          PixelVault lee sus datos desde la API en <code>{API_URL}</code>. Revisa que el backend esté encendido y recarga.
        </p>
        <pre className="d-inline-block bg-dark text-info p-3 rounded">cd backend &amp;&amp; ./mvnw spring-boot:run</pre>
      </Aviso>
    )
  })
