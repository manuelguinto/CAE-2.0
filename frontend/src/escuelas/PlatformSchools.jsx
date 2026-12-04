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
    <details className="rounded-xl border border-[#dbe5ef] p-4">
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
    </details>
  )
}
