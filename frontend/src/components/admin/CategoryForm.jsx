// Formulario de categoría para crear (categoria = null) o editar.
// Props: categoria, nombresExistentes (de las otras categorías, en minúsculas), onGuardar(datos), onCancelar()
import { useState } from 'react'
import FormField from '../common/FormField.jsx'
import { requerido, validarLargo } from '../../utils/validaciones.js'
import { comprimirImagen } from '../../utils/imagen.js'

function validar(form, nombresExistentes) {
  return {
    nombre:
      requerido(form.nombre, 'el nombre') ??
      validarLargo(form.nombre, 2, 40, 'El nombre') ??
      (nombresExistentes.includes(form.nombre.trim().toLowerCase()) ? 'Ya existe una categoría con ese nombre' : null),
  }
}

export default function CategoryForm({ categoria, nombresExistentes, onGuardar, onCancelar }) {
  const esNueva = !categoria
  const [form, setForm] = useState({ nombre: categoria?.nombre ?? '', imagen: categoria?.imagen ?? '' })
  const [intentoEnviar, setIntentoEnviar] = useState(false)
  const [errorImagen, setErrorImagen] = useState('')

  const errores = validar(form, nombresExistentes)
  // El error del nombre aparece apenas se escribe algo, o al intentar guardar
  const errorNombre = form.nombre || intentoEnviar ? errores.nombre : null

  function cambiar(evento) {
    const { name, value } = evento.target
    setForm((actual) => ({ ...actual, [name]: value }))
  }

  // La imagen se sube desde el equipo y se guarda comprimida en base64 (igual que las portadas del blog)
  async function subirImagen(evento) {
    setErrorImagen('')
    const archivo = evento.target.files[0]
    if (!archivo) return
    try {
      const dataUrl = await comprimirImagen(archivo, 600)
      setForm((actual) => ({ ...actual, imagen: dataUrl }))
    } catch (e) {
      setErrorImagen(e.message)
    }
  }

  function manejarEnvio(evento) {
    evento.preventDefault()
    setIntentoEnviar(true)
    if (errores.nombre) return
    onGuardar({ nombre: form.nombre.trim(), imagen: form.imagen })
  }

  return (
    <form onSubmit={manejarEnvio} noValidate>
      <FormField id="nombre" label="Nombre" value={form.nombre} onChange={cambiar} error={errorNombre} requerido maxLength={40} />
      <div className="mb-3">
        <label htmlFor="archivoImagen" className="form-label">Imagen (opcional)</label>
        <input id="archivoImagen" type="file" accept="image/*" className="form-control" onChange={subirImagen} />
        {errorImagen && <div className="text-danger small mt-1">{errorImagen}</div>}
        {form.imagen && (
          <div className="d-flex align-items-center gap-2 mt-2">
            <img src={form.imagen} alt="Vista previa de la categoría" width="64" height="64" className="rounded object-fit-cover" />
            <button type="button" className="btn btn-sm btn-outline-danger" onClick={() => setForm((actual) => ({ ...actual, imagen: '' }))}>
              Quitar imagen
            </button>
          </div>
        )}
      </div>
      <div className="d-flex gap-2">
        <button type="submit" className="btn btn-primary">{esNueva ? 'Crear categoría' : 'Guardar cambios'}</button>
        {!esNueva && <button type="button" className="btn btn-outline-light" onClick={onCancelar}>Cancelar</button>}
      </div>
    </form>
  )
}
