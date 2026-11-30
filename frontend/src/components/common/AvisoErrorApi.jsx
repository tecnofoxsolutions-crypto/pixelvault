// Aviso flotante cuando la API rechaza un cambio (por ejemplo, un código de producto repetido o sin permisos).
// db.js lo dispara con un evento del navegador; así ninguna página tiene que manejar ese error por su cuenta.
import { useEffect, useState } from 'react'
import { EVENTO_ERROR } from '../../data/db.js'

export default function AvisoErrorApi() {
  const [mensaje, setMensaje] = useState('')

  useEffect(() => {
    function mostrar(evento) {
      setMensaje(evento.detail)
    }
    window.addEventListener(EVENTO_ERROR, mostrar)
    return () => window.removeEventListener(EVENTO_ERROR, mostrar)
  }, [])

  // Se oculta solo después de 6 segundos
  useEffect(() => {
    if (!mensaje) return
    const temporizador = setTimeout(() => setMensaje(''), 6000)
    return () => clearTimeout(temporizador)
  }, [mensaje])

  if (!mensaje) return null
  return (
    <div className="position-fixed bottom-0 end-0 p-3" style={{ zIndex: 1080 }} role="alert" aria-live="assertive">
      <div className="alert alert-danger d-flex align-items-start gap-2 shadow mb-0">
        <span>No se pudo guardar el cambio: {mensaje}. Los datos se volvieron a cargar desde el servidor.</span>
        <button type="button" className="btn-close" aria-label="Cerrar" onClick={() => setMensaje('')} />
      </div>
    </div>
  )
}
