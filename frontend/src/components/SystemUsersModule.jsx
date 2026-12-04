import { useEffect, useState } from 'react'
import {
  actualizarUsuarioSistema,
  crearUsuarioSistema,
  eliminarUsuarioSistema,
  generarClaveUsuarioSistema,
  listarUsuariosSistema,
} from '../api'
import SystemCodeField from './SystemCodeField'
import { nombreVisibleUsuarioSistema } from '../utils/usuarioSistema'

const formularioInicial = {
  nombre: '',
  rol: '',
  tituloPuesto: '',
  activo: true,
}

export default function SystemUsersModule({ codigo, usuarioActual, schoolClient }) {
  const [usuarios, setUsuarios] = useState([])
  const [formulario, setFormulario] = useState(formularioInicial)
  const [idEditando, setIdEditando] = useState('')
  const [formularioAbierto, setFormularioAbierto] = useState(false)
  const [cargando, setCargando] = useState(true)
  const [guardando, setGuardando] = useState(false)
  const [error, setError] = useState('')
  const [mensaje, setMensaje] = useState('')
  const [renovacion, setRenovacion] = useState(null)

  useEffect(() => {
    cargarUsuarios()
  }, [codigo, schoolClient])

  async function cargarUsuarios() {
    setCargando(true)
    setError('')
    try {
      setUsuarios(await (schoolClient ? schoolClient.list() : listarUsuariosSistema(codigo)) || [])
    } catch (err) {
      setError(err.message || 'No se pudo consultar a los usuarios del sistema.')
    } finally {
      setCargando(false)
    }
  }

  function abrirNuevo() {
    setRenovacion(null)
    setFormulario(formularioInicial)
    setIdEditando('')
    setFormularioAbierto(true)
    setError('')
    setMensaje('')
  }

  function abrirEdicion(usuario) {
    setRenovacion(null)
    setFormulario({
      nombre: usuario.nombre || '',
      rol: usuario.rol || '',
      tituloPuesto: usuario.tituloPuesto || '',
      activo: usuario.activo,
    })
    setIdEditando(schoolClient ? usuario.documentoId : usuario.idUsuario)
    setFormularioAbierto(true)
    setError('')
    setMensaje('')
  }

  async function generarClave() {
    setGuardando(true)
    setError('')
    try {
      setRenovacion(await (schoolClient ? schoolClient.generate(idEditando)
        : generarClaveUsuarioSistema(idEditando, codigo)))
    } catch (err) {
      setError(err.message || 'No se pudo generar la clave.')
    } finally {
      setGuardando(false)
    }
  }

  function cambiarCampo(event) {
    const { name, value, type, checked } = event.target
    setFormulario(actual => ({
      ...actual,
      [name]: type === 'checkbox' ? checked : value,
    }))
  }

  async function guardar(event) {
    event.preventDefault()
    setGuardando(true)
    setError('')
    setMensaje('')
    try {
      const datos = {
        nombre: formulario.nombre.trim(),
        rol: formulario.rol.trim(),
        tituloPuesto: formulario.tituloPuesto.trim(),
      }
      const propia = idEditando && (schoolClient
        ? usuarios.some(item => item.documentoId === idEditando && item.propia)
        : String(usuarioActual?.idUsuario) === String(idEditando))
      let resultado
      let confirmacion
      if (idEditando) {
        datos.activo = formulario.activo
        if (renovacion) datos.renovacionId = renovacion.renovacionId
        resultado = schoolClient ? await schoolClient.update(idEditando, datos)
          : await actualizarUsuarioSistema(idEditando, datos, codigo)
        confirmacion = 'Usuario actualizado correctamente.'
        if (renovacion) confirmacion += propia
          ? ' Clave actualizada: ••••••. Vuelve a iniciar sesión.'
          : ' Clave actualizada: ••••••.'
      } else {
        if (schoolClient) {
          resultado = await schoolClient.create(datos)
          confirmacion = 'Administrador registrado correctamente.'
        } else {
          resultado = await crearUsuarioSistema(datos, codigo)
          confirmacion = `Usuario registrado correctamente. ID asignado: ${resultado.idUsuario}.`
        }
      }
      if (resultado?.codigoGenerado) {
        confirmacion += ` Código de acceso: ${resultado.codigoGenerado}.`
        if (propia) confirmacion += ' Guarda este código y vuelve a iniciar sesión.'
      }
      setMensaje(confirmacion)
      setRenovacion(null)
      setFormularioAbierto(false)
      setFormulario(formularioInicial)
      setIdEditando('')
      if (!propia || !renovacion) await cargarUsuarios()
    } catch (err) {
      setError(err.message || 'No se pudo guardar el usuario.')
    } finally {
      setGuardando(false)
    }
  }

  async function eliminar(usuario) {
    setError('')
    setMensaje('')
    try {
      if (schoolClient) await schoolClient.update(usuario.documentoId, { ...usuario, activo: false })
      else await eliminarUsuarioSistema(usuario.idUsuario, codigo)
      setMensaje(`Se desactivó el usuario ${usuario.idUsuario}.`)
      await cargarUsuarios()
    } catch (err) {
      setError(err.message || 'No se pudo eliminar el usuario.')
    }
  }

  return (
    <section className="app-card overflow-hidden" aria-labelledby="usuarios-sistema-titulo">
      <div className="flex flex-wrap items-center justify-between gap-4 border-b border-[#dbe5ef] p-5 sm:p-6">
        <div>
          <h2 id="usuarios-sistema-titulo" className="section-title">Usuarios de Sistema</h2>
          <p className="mt-1 text-sm text-cae-muted">Consulta, registra y administra el acceso del personal.</p>
        </div>
        <button type="button" className="btn-primary" onClick={abrirNuevo}>
          Registrar usuario
        </button>
      </div>

      <div className="space-y-4 p-5 sm:p-6">
        {mensaje && <p role="status" className="rounded-xl border border-emerald-200 bg-emerald-50 p-3 text-sm font-semibold text-emerald-800">{mensaje}</p>}
        {error && <p role="alert" className="rounded-xl border border-red-200 bg-red-50 p-3 text-sm font-semibold text-red-700">{error}</p>}

        {formularioAbierto && (
          <form onSubmit={guardar} className="rounded-2xl border border-slate-200 bg-slate-50 p-4 sm:p-5">
            <div className="mb-4 flex items-center justify-between gap-3">
              <h3 className="font-bold text-cae-navy">
                {idEditando ? `Editar usuario ${idEditando}` : 'Nuevo usuario de sistema'}
              </h3>
              <button type="button" className="btn-secondary" onClick={() => {
                setRenovacion(null)
                setFormularioAbierto(false)
              }} disabled={guardando}>
                Cancelar
              </button>
            </div>

            <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
              <Campo label="Nombre completo" name="nombre" value={formulario.nombre} onChange={cambiarCampo} required />
              {schoolClient ? <p className="self-center text-sm font-semibold">Rol: Administrador escolar</p>
                : <Campo label="Rol" name="rol" value={formulario.rol} onChange={cambiarCampo} placeholder="Ej. Administrativo" required />}
              <Campo label="Título del puesto" name="tituloPuesto" value={formulario.tituloPuesto} onChange={cambiarCampo} placeholder="Ej. Lic" />
              {idEditando && idEditando !== 'cae-plataforma-local-cloud' &&
                <SystemCodeField code={renovacion?.codigoGenerado} onGenerate={generarClave} disabled={guardando} />}
              {idEditando && (
                <label className="flex items-center gap-3 self-end rounded-xl border border-slate-200 bg-white px-4 py-3 text-sm font-semibold">
                  <input type="checkbox" name="activo" checked={formulario.activo} onChange={cambiarCampo}
                    disabled={schoolClient && usuarios.some(item => item.documentoId === idEditando && item.propia)} />
                  Usuario activo
                </label>
              )}
            </div>
            {!idEditando && <p className="mt-3 text-xs text-cae-muted">El código se genera al crear la cuenta y se muestra en la confirmación.</p>}
            <button type="submit" className="btn-primary mt-4" disabled={guardando}>
              {guardando ? 'Guardando…' : idEditando ? 'Guardar cambios' : 'Registrar usuario'}
            </button>
          </form>
        )}

        {cargando ? (
          <p className="py-6 text-center text-sm text-cae-muted">Cargando usuarios…</p>
        ) : usuarios.length === 0 ? (
          <p className="rounded-xl bg-cae-surfaceBlue p-4 text-sm text-cae-muted">No hay usuarios de sistema registrados.</p>
        ) : (
          <div className="overflow-x-auto rounded-xl border border-slate-200">
            <table className="w-full min-w-[720px] text-left text-sm">
              <thead className="bg-cae-surfaceBlue text-cae-navy">
                <tr>
                  <th className="p-3">ID</th>
                  <th className="p-3">Nombre</th>
                  <th className="p-3">Rol</th>
                  <th className="p-3">Estado</th>
                  <th className="p-3">Acciones</th>
                </tr>
              </thead>
              <tbody>
                {usuarios.map(item => (
                  <tr key={item.documentoId ?? item.idUsuario} className="border-t border-slate-200">
                    <td className="p-3 font-semibold">{item.idUsuario}</td>
                    <td className="p-3">{nombreVisibleUsuarioSistema(item)}</td>
                    <td className="p-3">{item.rol}</td>
                    <td className="p-3">
                      <span className={`rounded-full px-2.5 py-1 text-xs font-bold ${item.activo ? 'bg-emerald-100 text-emerald-800' : 'bg-slate-200 text-slate-700'}`}>
                        {item.activo ? 'Activo' : 'Inactivo'}
                      </span>
                    </td>
                    <td className="p-3">
                      <div className="flex flex-wrap gap-2">
                        {(!schoolClient || item.documentoId) && <button type="button" className="btn-secondary px-3 py-2" onClick={() => abrirEdicion(item)}>
                          Editar
                        </button>}
                        {item.activo && (schoolClient ? item.documentoId && !item.propia : item.idUsuario !== usuarioActual?.idUsuario) && (
                          <button type="button" className="btn-secondary px-3 py-2" onClick={() => eliminar(item)}>
                            {schoolClient ? 'Desactivar' : 'Eliminar'}
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </section>
  )
}

function Campo({ label, name, value, onChange, required = false, ...props }) {
  return (
    <label className="block text-sm font-semibold text-cae-ink">
      {label}{required ? ' *' : ' (opcional)'}
      <input
        className="form-input mt-2 font-normal"
        name={name}
        value={value}
        onChange={onChange}
        required={required}
        {...props}
      />
    </label>
  )
}
