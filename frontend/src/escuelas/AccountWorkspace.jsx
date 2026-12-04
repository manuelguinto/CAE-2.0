import { useEffect, useMemo, useState } from 'react'
import SystemUsersModule from '../components/SystemUsersModule'
import SystemCodeField from '../components/SystemCodeField'
import PlatformSchools from './PlatformSchools'
import SchoolWorkspace from './SchoolWorkspace'
import { pathSegment, requestSchool, schoolErrorMessage, schoolPath } from './api'

export default function AccountWorkspace({ session, onExpired }) {
  const platform = session.rol === 'PLATAFORMA' && session.escuelaId === null
  const [tab, setTab] = useState('inicio')
  const [revision, setRevision] = useState(0)
  const schoolClient = useMemo(() => {
    const call = async (path, options) => {
      try {
        return await requestSchool(session.token, path, { signal: session.scope.signal, ...options })
      } catch (error) {
        if (error.status === 401) onExpired()
        throw new Error(schoolErrorMessage(error))
      }
    }
    return {
      list: () => call('/usuarios-sistema'),
      create: ({ nombre, tituloPuesto }) => call(schoolPath(session.escuelaId) + '/administradores', {
        method: 'POST', body: { nombre, tituloPuesto },
      }),
      update: (id, { nombre, tituloPuesto, activo, renovacionId }) => call('/usuarios-sistema/' + pathSegment(id), {
        method: 'PUT', body: { nombre, tituloPuesto, activo, renovacionId }, empty: true,
      }),
      generate: id => call('/usuarios-sistema/' + pathSegment(id) + '/generar-clave', { method: 'POST' }),
    }
  }, [session, onExpired])
  const refresh = () => setRevision(value => value + 1)
  if (!platform) return (
    <main className="mx-auto max-w-7xl px-4 py-6 sm:px-6 lg:px-8">
      <SchoolWorkspace school={session.school} token={session.token} scope={session.scope} onExpired={onExpired}
        subtitle={[session.nombre, session.school.nombre].filter(Boolean).join(' · ')}
        usersPanel={<SystemUsersModule schoolClient={schoolClient} />} />
    </main>
  )
  return (
    <main className="mx-auto max-w-6xl space-y-5 px-4 py-6 sm:px-6">
      <nav aria-label="Menú principal" className="flex flex-wrap gap-3">
        <button type="button" className="btn-secondary" aria-pressed={tab === 'inicio'} onClick={() => setTab('inicio')}>
          Configuración de sistema
        </button>
        <button type="button" className="btn-secondary" aria-pressed={tab === 'usuarios'} onClick={() => setTab('usuarios')}>
          Usuarios de Sistema
        </button>
      </nav>
      {tab === 'inicio' ? <>
        <PlatformSchools session={session} revision={revision} onExpired={onExpired} />
        <ProvisionForm session={session} platform onExpired={onExpired} onSaved={refresh} />
      </> : <SystemDirectory session={session} revision={revision} onExpired={onExpired} onSaved={refresh} editable />}
    </main>
  )
}

function SystemDirectory({ session, revision, onExpired, onSaved, editable = false }) {
  const [result, setResult] = useState({ users: null, error: '' })
  const [selected, setSelected] = useState(null)
  const [message, setMessage] = useState('')
  useEffect(() => {
    let current = true
    requestSchool(session.token, '/usuarios-sistema', { signal: session.scope.signal }).then(users => {
      if (current) setResult({ users, error: '' })
    }).catch(error => {
      if (!current || session.scope.signal.aborted) return
      if (error.status === 401) onExpired()
      else setResult({ users: null, error: schoolErrorMessage(error) })
    })
    return () => { current = false }
  }, [session, revision, onExpired])

  return (
    <section className="app-card space-y-4 p-5">
      <h2 className="section-title">Usuarios de Sistema</h2>
      {message && <p role="status">{message}</p>}
      {selected && <UserEditor key={selected.documentoId} user={selected} session={session} onExpired={onExpired}
        onCancel={() => setSelected(null)} onSaved={renewed => {
          setSelected(null)
          setMessage(renewed
            ? `Usuario actualizado. Clave: ••••••.${selected.propia ? ' Vuelve a iniciar sesión.' : ''}`
            : 'Usuario actualizado.')
          if (!selected.propia || !renewed) onSaved()
        }} />}
      {result.error ? <p role="alert">{result.error}</p> : !result.users ? <p role="status">Cargando usuarios.</p>
        : result.users.length === 0 ? <p>No hay usuarios registrados.</p> : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="bg-cae-surfaceBlue">
                <tr>{['Usuario', 'Nombre', 'Rol', 'Escuela', 'Estado', ...(editable ? ['Acciones'] : [])].map(label =>
                  <th key={label} scope="col" className="p-2">{label}</th>)}</tr>
              </thead>
              <tbody className="divide-y">
                {result.users.map((user, index) => <tr key={`${user.escuelaId ?? ''}:${user.idUsuario}:${index}`}>
                  <td className="p-2">{user.idUsuario}</td><td className="p-2">{user.nombre}</td>
                  <td className="p-2">{user.rol}</td><td className="p-2">{user.escuelaId ?? 'Sin plantel'}</td>
                  <td className="p-2">{user.activo ? 'Activo' : 'Inactivo'}</td>
                  {editable && <td className="p-2">{user.documentoId && <button type="button" className="btn-secondary"
                    aria-label={`Editar ${user.nombre ?? user.idUsuario}`}
                    onClick={() => { setMessage(''); setSelected(user) }}>Editar</button>}</td>}
                </tr>)}
              </tbody>
            </table>
          </div>
        )}
    </section>
  )
}

function UserEditor({ user, session, onExpired, onCancel, onSaved }) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [renovacion, setRenovacion] = useState(null)
  const path = '/usuarios-sistema/' + pathSegment(user.documentoId)

  async function generate() {
    setBusy(true)
    setError('')
    try {
      const result = await requestSchool(session.token, path + '/generar-clave', {
        signal: session.scope.signal, method: 'POST',
      })
      setRenovacion(result)
    } catch (failure) {
      if (session.scope.signal.aborted) return
      if (failure.status === 401) onExpired()
      else setError(schoolErrorMessage(failure))
    } finally {
      if (!session.scope.signal.aborted) setBusy(false)
    }
  }

  async function save(event) {
    event.preventDefault()
    if (busy) return
    const fields = new FormData(event.currentTarget)
    const body = Object.fromEntries(fields)
    body.activo = fields.has('activo')
    if (renovacion) body.renovacionId = renovacion.renovacionId
    setBusy(true)
    setError('')
    try {
      await requestSchool(session.token, path, {
        signal: session.scope.signal, method: 'PUT', body, empty: true,
      })
      const renewed = Boolean(renovacion)
      setRenovacion(null)
      onSaved(renewed)
    } catch (failure) {
      if (session.scope.signal.aborted) return
      if (failure.status === 401) onExpired()
      else setError(schoolErrorMessage(failure))
    } finally {
      if (!session.scope.signal.aborted) setBusy(false)
    }
  }
  return <form onSubmit={save} autoComplete="off" className="rounded-xl border p-4">
    <fieldset disabled={busy} className="grid gap-3 sm:grid-cols-2">
      <legend className="mb-2 font-semibold">Editar usuario</legend>
      <Field name="nombre" label="Nombre" defaultValue={user.nombre ?? ''} />
      <Field name="rol" label="Rol" defaultValue={user.rol ?? ''} required={false} />
      <Field name="tituloPuesto" label="Puesto" defaultValue={user.tituloPuesto ?? ''} required={false} />
      {user.documentoId !== 'cae-plataforma-local-cloud' &&
        <SystemCodeField code={renovacion?.codigoGenerado} onGenerate={generate} disabled={busy} />}
      <label className="flex items-center gap-2"><input type="checkbox" name="activo" defaultChecked={user.activo} /> Activo</label>
      <div className="flex gap-2">
        <button className="btn-primary" type="submit">Guardar cambios</button>
        <button className="btn-secondary" type="button" onClick={onCancel}>Cancelar</button>
      </div>
    </fieldset>
    {error && <p role="alert" className="mt-3">{error}</p>}
  </form>
}

function ProvisionForm({ session, platform = false, onExpired, onSaved }) {
  const [busy, setBusy] = useState(false)
  const [notice, setNotice] = useState('')
  async function save(event) {
    event.preventDefault()
    if (busy) return
    const form = event.currentTarget
    const body = Object.fromEntries(new FormData(form))
    const path = platform ? '/plataforma/escuelas' : schoolPath(session.escuelaId) + '/administradores'
    setBusy(true)
    setNotice('')
    try {
      const result = await requestSchool(session.token, path, { signal: session.scope.signal, method: 'POST', body })
      form.reset()
      onSaved()
      const message = platform ? 'Escuela y responsable registrados.' : 'Administrador registrado.'
      setNotice(result?.codigoGenerado ? `${message} Código de acceso: ${result.codigoGenerado}.` : message)
    } catch (error) {
      if (session.scope.signal.aborted) return
      if (error.status === 401) onExpired()
      else setNotice(error.validationMessage ?? schoolErrorMessage(error))
    } finally {
      if (!session.scope.signal.aborted) setBusy(false)
    }
  }
  return (
    <section className="app-card p-5">
      <h2 className="section-title">{platform ? 'Crear escuela' : 'Agregar administrador'}</h2>
      <form onSubmit={save} autoComplete="off" className="mt-4">
        <fieldset disabled={busy} className="grid gap-3 sm:grid-cols-2">
          {platform ? <>
            <Field name="escuelaId" label="Identificador de escuela" />
            <Field name="nombre" label="Nombre de escuela" />
            <Field name="zonaHoraria" label="Zona horaria" defaultValue="America/Mexico_City" />
          </> : <Field name="usuario" label="Identificador del administrador" />}
          <Field name={platform ? 'nombreUsuario' : 'nombre'} label={platform ? 'Nombre del responsable' : 'Nombre del administrador'} />
          <p className="text-sm text-cae-muted">El código de acceso se generará al guardar.</p>
          <div><button type="submit" className="btn-primary">{platform ? 'Crear escuela' : 'Agregar administrador'}</button></div>
        </fieldset>
        {notice && <p role="status" className="mt-3">{notice}</p>}
      </form>
    </section>
  )
}

function Field({ name, label, type = 'text', defaultValue, required = true }) {
  return <label className="form-label">{label}
    <input type={type} name={name} className="form-input mt-1" required={required} defaultValue={defaultValue}
      autoComplete={type === 'password' ? 'new-password' : undefined} />
  </label>
}
