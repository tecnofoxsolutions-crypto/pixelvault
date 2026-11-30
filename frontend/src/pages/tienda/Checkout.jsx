// DUEÑO: Emanuel (HU-37). Página /checkout: datos del cliente, dirección, tipo de entrega y resumen a pagar.
import { useEffect, useState } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { useAuth } from '../../context/AuthContext.jsx'
import { useCart } from '../../context/CartContext.jsx'
import AlertMessage from '../../components/common/AlertMessage.jsx'
import CustomerForm from '../../components/compra/CustomerForm.jsx'
import CuentaNuevaForm from '../../components/compra/CuentaNuevaForm.jsx'
import AddressForm from '../../components/compra/AddressForm.jsx'
import DeliveryOptions from '../../components/compra/DeliveryOptions.jsx'
import OrderSummaryTable from '../../components/compra/OrderSummaryTable.jsx'
import { calcularDespacho } from '../../components/compra/despacho.js'
import { CLAVE_BORRADOR_CHECKOUT, procesarPago } from '../../components/compra/pago.js'
import { formatoCLP } from '../../utils/formatoCLP.js'
import db from '../../data/db.js'
import { formatearRut, requerido, validarCorreo, validarLargo, validarRut } from '../../utils/validaciones.js'
import '../../components/carrito/carrito.css'

// El formulario se guarda en sessionStorage para no perderlo si el pago falla o el cliente vuelve al carrito
const CLAVE_BORRADOR = CLAVE_BORRADOR_CHECKOUT

const formularioVacio = {
  nombre: '',
  apellidos: '',
  correo: '',
  calle: '',
  depto: '',
  region: '',
  comuna: '',
  indicaciones: '',
  tipoEntrega: 'despacho',
  // Solo sin sesión (CF-20): datos para crear la cuenta. Las contraseñas nunca se guardan en el borrador.
  rut: '',
  clave: '',
  confirmacion: '',
}

const NO_GUARDAR = ['clave', 'confirmacion']

// Se parte de los datos del usuario con sesión y encima se ponen SOLO los campos que el cliente ya escribió
// (borrador). Antes el borrador completo tenía prioridad, y un borrador vacío borraba los datos del usuario (CF-08).
function formularioInicial(usuario) {
  const base = !usuario
    ? formularioVacio
    : {
        ...formularioVacio,
        nombre: usuario.nombre ?? '',
        apellidos: usuario.apellidos ?? '',
        correo: usuario.correo ?? '',
        calle: usuario.direccion ?? '',
        region: usuario.region ?? '',
        comuna: usuario.comuna ?? '',
      }

  let borrador = {}
  try {
    borrador = JSON.parse(sessionStorage.getItem(CLAVE_BORRADOR)) ?? {}
  } catch {
    // borrador dañado: se ignora
  }
  const escritos = Object.fromEntries(Object.entries(borrador).filter(([, valor]) => valor !== '' && valor != null))
  return { ...base, ...escritos }
}

// Reglas extra cuando no hay sesión: la compra crea una cuenta de Cliente (CF-20)
function validarCuentaNueva(form) {
  const usuarios = db.getAll('usuarios')
  const correo = form.correo.trim().toLowerCase()
  return {
    correo: usuarios.some((u) => u.correo?.toLowerCase() === correo) ? 'Este correo ya tiene una cuenta: inicia sesión' : null,
    rut: validarRut(form.rut) ?? (usuarios.some((u) => formatearRut(u.rut) === formatearRut(form.rut)) ? 'Este RUT ya está registrado' : null),
    clave: requerido(form.clave, 'la contraseña') ?? validarLargo(form.clave, 6, 30, 'La contraseña'),
    confirmacion: requerido(form.confirmacion, 'la confirmación') ?? (form.confirmacion !== form.clave ? 'Las contraseñas no coinciden' : null),
  }
}

// Devuelve { campo: 'mensaje de error' | null } con todas las reglas del formulario
function validar(form, conCuentaNueva) {
  const cuenta = conCuentaNueva ? validarCuentaNueva(form) : {}
  return {
    ...cuenta,
    nombre: requerido(form.nombre, 'el nombre') ?? validarLargo(form.nombre, 2, 50, 'El nombre'),
    apellidos: requerido(form.apellidos, 'los apellidos') ?? validarLargo(form.apellidos, 2, 60, 'Los apellidos'),
    correo: validarCorreo(form.correo) ?? cuenta.correo ?? null,
    calle: requerido(form.calle, 'la calle y número') ?? validarLargo(form.calle, 5, 100, 'La dirección'),
    depto: validarLargo(form.depto, 0, 30, 'El depto.'),
    region: requerido(form.region, 'la región'),
    comuna: requerido(form.comuna, 'la comuna'),
    indicaciones: validarLargo(form.indicaciones, 0, 200, 'Las indicaciones'),
  }
}

export default function Checkout() {
  const { usuario, registrar } = useAuth()
  const { items, total: subtotal, vaciar } = useCart()
  const navigate = useNavigate()

  const [form, setForm] = useState(() => formularioInicial(usuario))
  const [tocados, setTocados] = useState({})
  const [intentoPagar, setIntentoPagar] = useState(false)
  const [simularRechazo, setSimularRechazo] = useState(false)
  const [aviso, setAviso] = useState(null)
  // Mientras la API procesa la compra se bloquea el botón para no pagar dos veces
  const [procesando, setProcesando] = useState(false)

  // Guardar el borrador cada vez que cambia el formulario (no si el carrito está vacío: esa visita no escribió nada)
  useEffect(() => {
    if (items.length > 0) {
      const borrador = Object.fromEntries(Object.entries(form).filter(([campo]) => !NO_GUARDAR.includes(campo)))
      sessionStorage.setItem(CLAVE_BORRADOR, JSON.stringify(borrador))
    }
  }, [form, items.length])

  // Sin productos no hay nada que pagar
  if (items.length === 0) return <Navigate to="/carrito" replace />

  const despacho = calcularDespacho(form.tipoEntrega)
  const total = subtotal + despacho
  const errores = validar(form, !usuario)
  const hayErrores = Object.values(errores).some(Boolean)

  // Un error solo se muestra si el campo ya se tocó o si se intentó pagar
  const erroresVisibles = Object.fromEntries(
    Object.entries(errores).map(([campo, error]) => [campo, tocados[campo] || intentoPagar ? error : null])
  )

  function cambiarCampo(campo, valor) {
    setForm((actual) => {
      const nuevo = { ...actual, [campo]: valor }
      // Si cambia la región, la comuna elegida ya no corresponde
      if (campo === 'region') nuevo.comuna = ''
      return nuevo
    })
  }

  function tocarCampo(campo) {
    setTocados((actual) => ({ ...actual, [campo]: true }))
  }

  async function pagar(evento) {
    evento.preventDefault()
    if (procesando) return
    setIntentoPagar(true)
    if (hayErrores) {
      setAviso({ tipo: 'danger', mensaje: 'Revisa los campos marcados en rojo antes de pagar.' })
      // Llevar al cliente al primer campo con error (el id de cada campo es su nombre)
      const primerError = Object.keys(errores).find((campo) => errores[campo])
      document.getElementById(primerError)?.focus()
      return
    }

    // Sin sesión: primero se crea la cuenta (queda con la sesión iniciada) y la orden se asocia a ella
    let comprador = usuario
    if (!comprador) {
      setProcesando(true)
      const cuenta = await registrar({
        nombre: form.nombre.trim(),
        apellidos: form.apellidos.trim(),
        correo: form.correo,
        rut: formatearRut(form.rut),
        clave: form.clave,
        region: form.region,
        comuna: form.comuna,
        direccion: form.calle.trim(),
      })
      if (!cuenta.ok) {
        setProcesando(false)
        setAviso({ tipo: 'danger', mensaje: cuenta.error })
        return
      }
      comprador = cuenta.usuario
    }

    setProcesando(true)
    const resultado = await procesarPago({ form, items, usuario: comprador, simularRechazo })
    setProcesando(false)
    if (!resultado.ok) {
      // Rechazado: el carrito y el borrador se mantienen para poder reintentar
      navigate('/compra/error', { state: { motivo: resultado.motivo, detalle: resultado.detalle } })
      return
    }
    // Aprobado: se navega a la boleta y se limpian el carrito y el borrador
    navigate(`/compra/exito/${resultado.orden.numero}`, { replace: true })
    sessionStorage.removeItem(CLAVE_BORRADOR)
    vaciar()
  }

  return (
    <div className="container py-4 py-md-5">
      <h1 className="h3 font-arcade text-light mb-4">Checkout</h1>

      <AlertMessage tipo={aviso?.tipo} mensaje={aviso?.mensaje} onCerrar={() => setAviso(null)} />

      <form className="row g-4" onSubmit={pagar} noValidate>
        <div className="col-12 col-lg-7">
          <div className="card card-resumen">
            <div className="card-body d-grid gap-3">
              <CustomerForm datos={form} errores={erroresVisibles} onCambiar={cambiarCampo} onTocar={tocarCampo} />
              {!usuario && (
                <CuentaNuevaForm datos={form} errores={erroresVisibles} onCambiar={cambiarCampo} onTocar={tocarCampo} />
              )}
              <AddressForm datos={form} errores={erroresVisibles} onCambiar={cambiarCampo} onTocar={tocarCampo} />
              <DeliveryOptions valor={form.tipoEntrega} onCambiar={(valor) => cambiarCampo('tipoEntrega', valor)} />
            </div>
          </div>
        </div>

        <div className="col-12 col-lg-5">
          <div className="card card-resumen shadow">
            <div className="card-body">
              <h2 className="h5 font-arcade text-info mb-3">Tu pedido</h2>
              <OrderSummaryTable items={items} subtotal={subtotal} despacho={despacho} total={total} />

              <div className="text-center border border-info rounded py-3 my-3">
                <div className="small text-secondary">Total a pagar</div>
                <div className="display-6 fw-bold text-info">{formatoCLP(total)}</div>
              </div>

              <div className="form-check mb-3">
                <input
                  id="simularRechazo"
                  className="form-check-input"
                  type="checkbox"
                  checked={simularRechazo}
                  onChange={(evento) => setSimularRechazo(evento.target.checked)}
                />
                <label htmlFor="simularRechazo" className="form-check-label small text-warning">
                  Demo: simular pago rechazado
                </label>
              </div>

              <div className="d-grid gap-2">
                <button type="submit" className="btn btn-primary btn-arcade py-2" disabled={procesando}>
                  {procesando ? 'Procesando…' : usuario ? 'Pagar ahora' : 'Crear cuenta y pagar'}
                </button>
                <Link to="/carrito" className="btn btn-link text-secondary">
                  Volver al carrito
                </Link>
              </div>
            </div>
          </div>
        </div>
      </form>
    </div>
  )
}
