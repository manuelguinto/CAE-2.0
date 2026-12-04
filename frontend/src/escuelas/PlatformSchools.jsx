import { useEffect, useState } from 'react'
import { pathSegment, requestSchool, schoolErrorMessage } from './api'

const endpoint = '/plataforma/escuelas'

export default function PlatformSchools({ session, revision, onExpired }) {
  const [schools, setSchools] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => {
    let current = true
    setError('')
    requestSchool(session.token, endpoint, { signal: session.scope.signal }).then(result => {
      if (!current || session.scope.signal.aborted) return
      if (!Array.isArray(result)) throw new Error('Formato de escuelas inválido.')
      setSchools(result)
    }).catch(failure => {
      if (!current || session.scope.signal.aborted) return
      if (failure.status === 401) onExpired()
      else setError(schoolErrorMessage(failure))
    })
    return () => { current = false }
  }, [session, revision, onExpired])

  return (
    <section className="app-card space-y-4 p-5" aria-labelledby="school-list">
      <h2 id="school-list" className="section-title">Escuelas registradas</h2>
      {error && <p role="alert">{error}</p>}
      {!error && !schools && <p role="status">Cargando escuelas…</p>}
      {schools?.length === 0 && <p>No hay escuelas registradas.</p>}
      {schools?.map(school => <SchoolSettings key={school.escuelaId} initial={school} session={session} onExpired={onExpired} />)}
    </section>
  )
}

function SchoolSettings({ initial, session, onExpired }) {
  const [school, setSchool] = useState(initial)
  const [open, setOpen] = useState(false)
  const [busy, setBusy] = useState(false)
  const [notice, setNotice] = useState('')

  async function save(event) {
    event.preventDefault()
    if (busy) return
    const data = new FormData(event.currentTarget)
    const body = {
      nombre: data.get('nombre').trim(),
      zonaHoraria: data.get('zonaHoraria').trim(),
      activo: data.get('activo') === 'on',
    }
    if (!body.nombre || !body.zonaHoraria) return
    setBusy(true)
    setNotice('')
    try {
      await requestSchool(session.token, `${endpoint}/${pathSegment(school.escuelaId)}`, {
        signal: session.scope.signal, method: 'PUT', body, empty: true,
      })
      if (session.scope.signal.aborted) return
      setSchool(previous => ({ ...previous, ...body }))
      setNotice('Escuela actualizada.')
    } catch (failure) {
      if (session.scope.signal.aborted) return
      if (failure.status === 401) onExpired()
      else setNotice(schoolErrorMessage(failure))
    } finally {
      if (!session.scope.signal.aborted) setBusy(false)
    }
  }

  return (
    <details className="rounded-xl border border-[#dbe5ef] p-4" onToggle={event => setOpen(event.currentTarget.open)}>
      <summary className="cursor-pointer font-semibold text-cae-navy">
        {school.nombre} · {school.escuelaId} · {school.activo ? 'Activa' : 'Inactiva'}
      </summary>
      <form className="mt-4" onSubmit={save}>
        <fieldset disabled={busy} className="grid items-end gap-3 sm:grid-cols-2">
          <legend className="sr-only">Editar {school.nombre}</legend>
          <label className="form-label">Nombre de escuela<input className="form-input mt-1" name="nombre" required defaultValue={school.nombre} /></label>
          <label className="form-label">Zona horaria<input className="form-input mt-1" name="zonaHoraria" required defaultValue={school.zonaHoraria} /></label>
          <label className="flex items-center gap-2 text-sm font-semibold">
            <input type="checkbox" name="activo" defaultChecked={school.activo} /> Escuela activa
          </label>
          <div><button className="btn-primary">Guardar cambios</button></div>
        </fieldset>
        {notice && <p role="status" className="mt-2">{notice}</p>}
      </form>
      {open && <SchoolAdministrators school={school} session={session} onExpired={onExpired} />}
    </details>
  )
}

function SchoolAdministrators({ school, session, onExpired }) {
  const [admins, setAdmins] = useState(null)
  const [adding, setAdding] = useState(false)
  const [deleting, setDeleting] = useState('')
  const [busy, setBusy] = useState(false)
  const [notice, setNotice] = useState('')
  const [error, setError] = useState('')
  const [revision, refresh] = useState(0)
  const path = `${endpoint}/${pathSegment(school.escuelaId)}/administradores`
  const { token, scope } = session

  useEffect(() => {
    const controller = new AbortController()
    requestSchool(token, path, { signal: AbortSignal.any([controller.signal, scope.signal]) })
      .then(result => { if (!controller.signal.aborted && !scope.signal.aborted) setAdmins(result) })
      .catch(failure => {
        if (controller.signal.aborted || scope.signal.aborted) return
        if (failure.status === 401) onExpired()
        else setError(schoolErrorMessage(failure))
      })
    return () => controller.abort()
  }, [token, scope, path, onExpired, revision])

  async function change(method, suffix, body, message) {
    setBusy(true)
    setError('')
    setNotice('')
    try {
      const result = await requestSchool(token, path + suffix, { signal: scope.signal, method, body })
      if (scope.signal.aborted) return
      setNotice(result?.codigoGenerado ? `${message} Código de acceso: ${result.codigoGenerado}.` : message)
      setAdding(false)
      setDeleting('')
      refresh(value => value + 1)
    } catch (failure) {
      if (scope.signal.aborted) return
      if (failure.status === 401) onExpired()
      else setError(schoolErrorMessage(failure))
    } finally {
      if (!scope.signal.aborted) setBusy(false)
    }
  }

  function create(event) {
    event.preventDefault()
    const data = new FormData(event.currentTarget)
    change('POST', '', {
      nombre: data.get('nombre').trim(), tituloPuesto: data.get('tituloPuesto').trim(),
    }, 'Administrador creado y vinculado a esta escuela.')
  }

  return <section className="mt-5 space-y-3 border-t border-slate-200 pt-4">
    <div className="flex flex-wrap items-center justify-between gap-2">
      <h3 className="font-bold text-cae-navy">Administradores de la escuela</h3>
      <button type="button" className="btn-secondary" disabled={busy || !school.activo || adding}
        onClick={() => { setAdding(true); setDeleting('') }}>Crear administrador</button>
    </div>
    {error && <p role="alert" className="text-sm text-red-700">{error}</p>}
    {notice && <p role="status" className="text-sm font-semibold text-emerald-700">{notice}</p>}
    {!admins && !error && <p role="status">Cargando administradores…</p>}
    {admins?.length === 0 && <p className="text-sm text-cae-muted">Esta escuela no tiene administradores registrados.</p>}
    {admins?.map(admin => <div key={admin.idUsuario} className="rounded-xl border border-slate-200 p-3">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <p>{admin.nombre} · {admin.activo ? 'Activo' : 'Inactivo'}</p>
        {deleting !== admin.idUsuario && <button type="button" className="btn-secondary text-red-700" disabled={busy}
          onClick={() => { setDeleting(admin.idUsuario); setAdding(false) }}>Eliminar administrador</button>}
      </div>
      {deleting === admin.idUsuario && <div className="mt-2 flex flex-wrap items-center gap-2">
        <p className="text-sm text-red-800">¿Eliminar definitivamente a este administrador? Perderá el acceso al plantel.</p>
        <button type="button" className="rounded-xl bg-red-700 px-4 py-2 font-semibold text-white" disabled={busy}
          onClick={() => change('DELETE', '/' + pathSegment(admin.idUsuario), undefined, 'Administrador eliminado.')}>Confirmar eliminación</button>
        <button type="button" className="btn-secondary" disabled={busy} onClick={() => setDeleting('')}>Cancelar</button>
      </div>}
    </div>)}
    {adding && <form onSubmit={create} className="rounded-xl bg-slate-50 p-4">
      <fieldset disabled={busy} className="grid items-end gap-3 sm:grid-cols-2">
        <legend className="sr-only">Nuevo administrador de escuela</legend>
        <label className="form-label">Nombre<input className="form-input" name="nombre" required /></label>
        <label className="form-label">Puesto<input className="form-input" name="tituloPuesto" /></label>
        <p className="text-sm text-cae-muted">El código de acceso se generará al guardar.</p>
        <div className="flex gap-2">
          <button className="btn-primary" type="submit">Guardar administrador</button>
          <button className="btn-secondary" type="button" onClick={() => setAdding(false)}>Cancelar</button>
        </div>
      </fieldset>
    </form>}
  </section>
}
