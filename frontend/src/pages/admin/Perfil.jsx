// DUEÑO: Emanuel (HU-52). Página /admin/perfil: el usuario en sesión edita sus datos y su contraseña.
// No depende del layout: si Jim agrega /perfil para clientes en la tienda, se puede reutilizar tal cual.
import { useAuth } from '../../context/AuthContext.jsx'
import db from '../../data/db.js'
import { api } from '../../data/api.js'
import PerfilForm from '../../components/perfil/PerfilForm.jsx'
import CambioClaveForm from '../../components/perfil/CambioClaveForm.jsx'
import { formatearRut } from '../../utils/validaciones.js'
import '../../components/carrito/carrito.css'

export default function Perfil() {
  const { usuario, refrescarUsuario } = useAuth()

  // Guarda los datos personales en la API. La API revisa que el correo y el RUT no sean de otro usuario.
  async function guardarDatos(datos) {
    try {
      const actualizado = await api.reemplazar('usuarios', usuario.id, {
        ...usuario,
        nombre: datos.nombre.trim(),
        apellidos: datos.apellidos.trim(),
        rut: formatearRut(datos.rut),
        correo: datos.correo.trim().toLowerCase(),
        region: datos.region,
        comuna: datos.comuna,
        direccion: datos.direccion.trim(),
      })
      // Se actualiza la sesión para que la barra muestre el nombre nuevo
      refrescarUsuario(actualizado)
      db.registrarMovimiento('Usuarios', 'Perfil actualizado', `${actualizado.nombre} ${actualizado.apellidos}`)
      return { ok: true }
    } catch (error) {
      return { ok: false, error: error.message }
    }
  }

  // La API cambia la contraseña solo si la actual es correcta (la compara con la versión cifrada)
  async function cambiarClave({ claveActual, claveNueva }) {
    try {
      await api.cambiarClave(claveActual, claveNueva)
      return { ok: true }
    } catch (error) {
      return { ok: false, error: error.message }
    }
  }

  return (
    <div className="container-fluid px-0">
      <div className="encabezado-panel mb-4">
        <h1 className="h3 text-light mb-1">Mi perfil</h1>
        <p className="text-secondary small mb-0">
          Usuario <strong>{usuario.usuario}</strong> · {usuario.rol}
        </p>
      </div>

      <div className="row g-4">
        <div className="col-12 col-xl-7">
          <div className="card card-resumen p-3 p-md-4 h-100">
            <PerfilForm usuario={usuario} onGuardar={guardarDatos} />
          </div>
        </div>
        <div className="col-12 col-xl-5">
          <div className="card card-resumen p-3 p-md-4 h-100">
            <CambioClaveForm onCambiar={cambiarClave} />
          </div>
        </div>
      </div>
    </div>
  )
}
