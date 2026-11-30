// Capa de datos de PixelVault, conectada a la API REST de Spring Boot (src/data/api.js).
// Colecciones: productos, categorias, usuarios, ordenes, blog, contactos y movimientos.
//
// Cómo funciona:
// 1. inicializar() pide a la API cada colección (GET) y la deja en memoria. Cada rol recibe solo lo que puede ver:
//    un visitante, el catálogo y el blog; un cliente, además sus órdenes; el admin, todo.
//    Se vuelve a llamar al iniciar y al cerrar sesión, para cargar lo que corresponde al nuevo usuario.
// 2. Las páginas leen desde esa copia en memoria, por eso getAll y getById responden al instante.
// 3. create, update y remove cambian la copia en memoria y envían el cambio a la API (POST, PUT o DELETE).
//    El historial de movimientos se registra cuando la API confirma el cambio.
//    Los envíos van en cola para respetar el orden. Si la API rechaza un cambio, se avisa en pantalla
//    y la colección se vuelve a cargar desde el servidor.
//
// Uso:
//   import db from '../../data/db.js'
//   db.getAll('productos')
//   db.getById('productos', 3)
//   db.create('productos', { nombre: '...' })
//   db.update('productos', 3, { stock: 10 })
//   db.remove('productos', 3)
import { api } from './api.js'
import { describirMovimiento } from '../utils/movimientos.js'

export const COLECCIONES = ['productos', 'categorias', 'usuarios', 'ordenes', 'blog', 'contactos', 'movimientos']
export const EVENTO_ERROR = 'pixelvault:error-api'

// Copia en memoria de cada colección, cargada desde la API
const cache = {}

// Ids temporales: lo creado en el navegador recibe un id negativo hasta que la API responde con el real
let ultimoTemporal = 0
const idsReales = {}

function idReal(coleccion, id) {
  return idsReales[coleccion]?.[id] ?? id
}

// Cola de envíos a la API: cada cambio espera al anterior para que lleguen en orden
let cola = Promise.resolve()
function enviar(coleccion, tarea) {
  cola = cola.then(tarea).catch((error) => {
    console.error('[API]', error.message)
    window.dispatchEvent(new CustomEvent(EVENTO_ERROR, { detail: error.message }))
    // La copia en memoria quedó distinta del servidor: se vuelve a cargar
    return recargarColeccion(coleccion).catch(() => {})
  })
  return cola
}

function copiar(valor) {
  return valor == null ? valor : structuredClone(valor)
}

function leer(coleccion) {
  return cache[coleccion] ?? []
}

function mismoId(a, b) {
  return String(a) === String(b)
}

function reemplazarEnCache(coleccion, id, nuevo) {
  cache[coleccion] = leer(coleccion).map((item) => (mismoId(item.id, id) ? nuevo : item))
}

// Pide una colección a la API. Si el rol no tiene permiso (401/403) queda vacía.
async function cargar(coleccion) {
  try {
    return await api.listar(coleccion)
  } catch (error) {
    if (error.status === 401 || error.status === 403) return []
    throw error
  }
}

export async function recargarColeccion(coleccion) {
  cache[coleccion] = await cargar(coleccion)
}

// Carga todas las colecciones que el usuario actual puede ver. main.jsx la espera antes de mostrar la app.
export async function inicializar() {
  await cola
  const resultados = await Promise.all(COLECCIONES.map(cargar))
  COLECCIONES.forEach((c, i) => {
    cache[c] = resultados[i]
  })
}

// Usuario con la sesión iniciada (lo guarda AuthContext en sessionStorage)
function usuarioEnSesion() {
  try {
    return JSON.parse(sessionStorage.getItem('pixelvault_usuario'))
  } catch {
    return null
  }
}

// Agrega una entrada al historial. La API decide quién la firma según el token, así nadie firma por otro.
export function registrarMovimiento(categoria, accion, detalle) {
  const usuario = usuarioEnSesion()
  if (!usuario) return // un visitante sin cuenta no deja movimientos
  const movimiento = {
    id: --ultimoTemporal,
    fecha: new Date().toISOString(),
    usuarioId: usuario.id,
    usuarioNombre: `${usuario.nombre} ${usuario.apellidos}`,
    rol: usuario.rol,
    categoria,
    accion,
    detalle,
  }
  if (usuario.rol === 'Administrador') cache.movimientos = [...leer('movimientos'), movimiento]
  const { id, ...sinId } = movimiento
  enviar('movimientos', () => api.crear('movimientos', sinId))
}

export function registrarCambio(coleccion, tipo, antes, despues) {
  if (coleccion === 'movimientos') return
  const movimiento = describirMovimiento(coleccion, tipo, antes, despues)
  if (movimiento) registrarMovimiento(movimiento.categoria, movimiento.accion, movimiento.detalle)
}

export function getAll(coleccion) {
  return copiar(leer(coleccion))
}

export function getById(coleccion, id) {
  return copiar(leer(coleccion).find((item) => mismoId(item.id, id)) ?? null)
}

export function create(coleccion, objeto) {
  const temporal = { ...objeto, id: --ultimoTemporal }
  cache[coleccion] = [...leer(coleccion), temporal]
  enviar(coleccion, async () => {
    const { id, ...sinId } = temporal
    const creado = await api.crear(coleccion, sinId)
    idsReales[coleccion] = { ...idsReales[coleccion], [temporal.id]: creado.id }
    reemplazarEnCache(coleccion, temporal.id, creado)
    // El historial se registra solo cuando la API confirmó el cambio
    registrarCambio(coleccion, 'crear', null, creado)
  })
  return copiar(temporal)
}

// Crea en el servidor y espera la respuesta (cuando la página necesita lo que asigna la API, como el ticket)
export async function crearEnServidor(coleccion, objeto) {
  await cola
  const creado = await api.crear(coleccion, objeto)
  if (cache[coleccion]) cache[coleccion] = [...leer(coleccion), creado]
  return copiar(creado)
}

export function update(coleccion, id, cambios) {
  const antes = leer(coleccion).find((item) => mismoId(item.id, id))
  if (!antes) return null
  const actualizado = { ...antes, ...cambios, id: antes.id }
  reemplazarEnCache(coleccion, antes.id, actualizado)
  enviar(coleccion, async () => {
    const real = idReal(coleccion, antes.id)
    const respuesta = await api.reemplazar(coleccion, real, { ...actualizado, id: real })
    // La API puede completar datos (ej: el historial de estados de una orden): se guarda su versión
    if (respuesta) reemplazarEnCache(coleccion, antes.id, respuesta)
    registrarCambio(coleccion, 'editar', antes, actualizado)
  })
  return copiar(actualizado)
}

export function remove(coleccion, id) {
  const eliminado = leer(coleccion).find((item) => mismoId(item.id, id))
  if (!eliminado) return false
  cache[coleccion] = leer(coleccion).filter((item) => !mismoId(item.id, id))
  enviar(coleccion, async () => {
    await api.eliminar(coleccion, idReal(coleccion, eliminado.id))
    registrarCambio(coleccion, 'eliminar', eliminado, null)
  })
  return true
}

// Agrega a la copia en memoria algo que ya creó la API (ej: la orden que devuelve la compra)
export function agregarLocal(coleccion, objeto) {
  cache[coleccion] = [...leer(coleccion), objeto]
}

// Espera a que todos los cambios pendientes lleguen a la API
export function sincronizado() {
  return cola
}

const db = {
  getAll,
  getById,
  create,
  crearEnServidor,
  update,
  remove,
  agregarLocal,
  registrarMovimiento,
  registrarCambio,
  recargarColeccion,
  inicializar,
  sincronizado,
}

export default db
