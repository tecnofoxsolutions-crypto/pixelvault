// Cliente de la API REST de PixelVault (backend Spring Boot, carpeta backend/ del repositorio).
// Cada colección es un recurso REST: GET /productos, GET /productos/3, POST /productos, PUT /productos/3, DELETE /productos/3
// Las rutas protegidas reciben el token JWT en el header Authorization: Bearer <token>.
//
// La URL sale de VITE_API_URL (.env en desarrollo, .env.production al compilar para AWS).
export const API_URL = import.meta.env.VITE_API_URL ?? 'http://localhost:8080/api'

const CLAVE_TOKEN = 'pixelvault_token'

// El token vive en sessionStorage: sobrevive a las recargas y se borra al cerrar la pestaña
export function leerToken() {
  return sessionStorage.getItem(CLAVE_TOKEN)
}

export function guardarToken(token) {
  if (token) sessionStorage.setItem(CLAVE_TOKEN, token)
  else sessionStorage.removeItem(CLAVE_TOKEN)
}

// Error con el código HTTP y el mensaje que devolvió la API (ej: 409 "Este correo ya tiene una cuenta")
export class ErrorApi extends Error {
  constructor(status, mensaje) {
    super(mensaje)
    this.status = status
  }
}

async function pedir(metodo, ruta, cuerpo) {
  const headers = {}
  if (cuerpo !== undefined) headers['Content-Type'] = 'application/json'
  const token = leerToken()
  if (token) headers.Authorization = `Bearer ${token}`

  let respuesta
  try {
    respuesta = await fetch(`${API_URL}/${ruta}`, {
      method: metodo,
      headers,
      body: cuerpo !== undefined ? JSON.stringify(cuerpo) : undefined,
    })
  } catch {
    throw new ErrorApi(0, 'No se pudo conectar con el servidor. Revisa tu conexión e inténtalo de nuevo.')
  }

  if (respuesta.status === 204) return null
  const datos = await respuesta.json().catch(() => null)
  if (!respuesta.ok) {
    throw new ErrorApi(respuesta.status, datos?.message ?? `La API respondió ${respuesta.status}`)
  }
  return datos
}

export const api = {
  // CRUD genérico por colección
  listar: (coleccion) => pedir('GET', coleccion),
  obtener: (coleccion, id) => pedir('GET', `${coleccion}/${id}`),
  crear: (coleccion, objeto) => pedir('POST', coleccion, objeto),
  reemplazar: (coleccion, id, objeto) => pedir('PUT', `${coleccion}/${id}`, objeto),
  eliminar: (coleccion, id) => pedir('DELETE', `${coleccion}/${id}`),

  // Cuenta
  login: (identificador, clave) => pedir('POST', 'auth/login', { identificador, clave }),
  registro: (datos) => pedir('POST', 'auth/registro', datos),
  yo: () => pedir('GET', 'auth/me'),
  cambiarClave: (claveActual, claveNueva) => pedir('PUT', 'auth/clave', { claveActual, claveNueva }),

  // Compra: la API valida stock, calcula el total y descuenta el stock
  comprar: (pedido) => pedir('POST', 'ordenes', pedido),
}
