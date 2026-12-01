// Sesión del usuario. Uso: const { usuario, login, logout, registrar, tieneRol, esStaff } = useAuth()
// La API valida la contraseña y devuelve un token JWT; el navegador nunca ve ni compara contraseñas.
// El token y el usuario quedan en sessionStorage: la sesión sobrevive a una recarga y termina al cerrar la pestaña.
import { createContext, useContext, useState } from 'react'
import db from '../data/db.js'
import { api, guardarToken, leerToken } from '../data/api.js'
import { esStaff } from '../data/permisos.js'
import { CLAVE_BORRADOR_CHECKOUT } from '../components/compra/pago.js'

const AuthContext = createContext(null)
const CLAVE_USUARIO = 'pixelvault_usuario'

function cargarSesion() {
  if (!leerToken()) return null
  try {
    return JSON.parse(sessionStorage.getItem(CLAVE_USUARIO))
  } catch {
    return null
  }
}

function guardarUsuario(usuario) {
  if (usuario) sessionStorage.setItem(CLAVE_USUARIO, JSON.stringify(usuario))
  else sessionStorage.removeItem(CLAVE_USUARIO)
}

// Al abrir la app (main.jsx): si hay un token guardado, se confirma con la API que siga vigente
export async function restaurarSesion() {
  if (!leerToken()) return
  try {
    guardarUsuario(await api.yo())
  } catch {
    guardarToken(null)
    guardarUsuario(null)
  }
}

export function AuthProvider({ children }) {
  const [usuario, setUsuario] = useState(cargarSesion)

  // Guarda el token, recarga los datos que puede ver este rol y deja la sesión iniciada
  async function iniciarSesionCon({ token, usuario: nuevo }) {
    guardarToken(token)
    guardarUsuario(nuevo)
    await db.inicializar()
    setUsuario(nuevo)
  }

  // Inicia sesión con nombre de usuario o correo. Devuelve { ok, error, usuario }
  async function login(identificador, clave) {
    try {
      const respuesta = await api.login(String(identificador ?? '').trim(), clave)
      await iniciarSesionCon(respuesta)
      const u = respuesta.usuario
      db.registrarMovimiento('Sesión', 'Inicio de sesión', `${u.nombre} ${u.apellidos} (${u.rol})`)
      return { ok: true, usuario: u }
    } catch (error) {
      return { ok: false, error: error.message }
    }
  }

  async function logout() {
    if (usuario) db.registrarMovimiento('Sesión', 'Cierre de sesión', `${usuario.nombre} ${usuario.apellidos} (${usuario.rol})`)
    // Los cambios pendientes (incluido este movimiento) se envían con el token: se borra cuando ya llegaron
    await db.sincronizado()
    guardarToken(null)
    guardarUsuario(null)
    // El borrador del checkout tiene datos personales: no debe verlo el siguiente usuario del navegador (CF-08)
    sessionStorage.removeItem(CLAVE_BORRADOR_CHECKOUT)
    setUsuario(null)
    // Sin sesión solo quedan los datos públicos (catálogo y blog)
    db.inicializar().catch(() => {})
  }

  // Crea un Cliente en la API y deja la sesión iniciada. Las validaciones de formulario van en la página Registro.
  async function registrar(datos) {
    try {
      const respuesta = await api.registro(datos)
      await iniciarSesionCon(respuesta)
      return { ok: true, usuario: respuesta.usuario }
    } catch (error) {
      return { ok: false, error: error.message }
    }
  }

  // tieneRol('Administrador') o tieneRol(['Administrador', 'Operador'])
  function tieneRol(roles) {
    if (!usuario) return false
    const lista = Array.isArray(roles) ? roles : [roles]
    return lista.includes(usuario.rol)
  }

  // Actualiza el usuario de la sesión (por ejemplo después de editar el perfil)
  function refrescarUsuario(actualizado) {
    if (!actualizado) return
    guardarUsuario(actualizado)
    setUsuario(actualizado)
  }

  const valor = { usuario, login, logout, registrar, tieneRol, refrescarUsuario, esStaff: esStaff(usuario) }
  return <AuthContext.Provider value={valor}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const contexto = useContext(AuthContext)
  if (!contexto) throw new Error('useAuth debe usarse dentro de <AuthProvider>')
  return contexto
}
