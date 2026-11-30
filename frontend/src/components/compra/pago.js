// DUEÑO: Emanuel (HU-38/39). Pago simulado: la API crea la orden, o se devuelve el motivo del rechazo.
import db from '../../data/db.js'
import { api } from '../../data/api.js'
import { calcularDespacho } from './despacho.js'
import { siguienteCodigo } from './ordenes.js'

// Clave del formulario de checkout guardado en sessionStorage (para reintentar sin perder los datos)
export const CLAVE_BORRADOR_CHECKOUT = 'pixelvault_checkout'

// Arma el objeto orden con la forma del contrato (ver AGENTS.md y docs/CAMBIOS-FINALES.md, CF-09 y CF-10)
function armarOrden({ form, items, usuario }) {
  const subtotal = items.reduce((suma, it) => suma + it.precio * it.cantidad, 0)
  const despacho = calcularDespacho(form.tipoEntrega)
  const fecha = new Date().toISOString()
  return {
    numero: siguienteCodigo(db.getAll('ordenes')),
    fecha,
    usuarioId: usuario?.id ?? null,
    cliente: { nombre: form.nombre.trim(), apellidos: form.apellidos.trim(), correo: form.correo.trim() },
    direccion: {
      calle: form.calle.trim(),
      depto: form.depto.trim(),
      region: form.region,
      comuna: form.comuna,
      indicaciones: form.indicaciones.trim(),
    },
    tipoEntrega: form.tipoEntrega,
    items: items.map(({ productoId, nombre, precio, cantidad, imagen }) => ({ productoId, nombre, precio, cantidad, imagen })),
    subtotal,
    despacho,
    total: subtotal + despacho,
    estado: 'En preparación',
    repartidorId: null,
    fotoEntrega: null,
    historialEstados: [
      {
        estado: 'En preparación',
        fecha,
        usuarioId: usuario?.id ?? null,
        usuarioNombre: `${form.nombre.trim()} ${form.apellidos.trim()} (compra)`,
      },
    ],
  }
}

// Procesa el pago. La API valida el stock, toma los precios de la base de datos, descuenta el stock
// y crea la orden PV en una sola transacción. Si se rechaza, no se toca ni la base de datos ni el carrito.
// Devuelve { ok: true, orden } o { ok: false, motivo, detalle }
export async function procesarPago({ form, items, usuario, simularRechazo }) {
  const orden = armarOrden({ form, items, usuario })

  if (simularRechazo) {
    return { ok: false, motivo: 'El medio de pago fue rechazado (simulación de demostración).', detalle: orden }
  }

  try {
    const creada = await api.comprar({
      tipoEntrega: orden.tipoEntrega,
      cliente: orden.cliente,
      direccion: orden.direccion,
      items: orden.items.map(({ productoId, nombre, cantidad }) => ({ productoId, nombre, cantidad })),
    })
    // La orden ya está en el servidor: se agrega a la copia local y se recarga el stock de los productos
    db.agregarLocal('ordenes', creada)
    db.registrarCambio('ordenes', 'crear', null, creada)
    await db.recargarColeccion('productos')
    return { ok: true, orden: creada }
  } catch (error) {
    const motivo = error.status === 409 ? `Stock insuficiente: ${error.message}` : error.message
    return { ok: false, motivo, detalle: orden }
  }
}
