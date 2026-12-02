import { useCallback, useEffect, useState } from 'react'
import { pathSegment, requestSchool, schoolErrorMessage, schoolPath } from './api'

const entries = data => Object.entries(data ?? {})
const byName = (a, b) => String(a[1].nombre ?? a[0]).localeCompare(String(b[1].nombre ?? b[0]), 'es')
const emptyCatalog = { grupos: {}, alumnos: {} }

export default function SchoolWorkspace({ school, token, scope, onExpired }) {
  const [catalog, setCatalog] = useState(emptyCatalog)
  const [status, setStatus] = useState({ loading: true, errors: [] })
  const [group, setGroup] = useState('')
  const [query, setQuery] = useState('')
  const [studentId, setStudentId] = useState('')
  const [operation, setOperation] = useState({ loading: false, message: '' })

  const ask = useCallback((path, options = {}) =>
    requestSchool(token, schoolPath(school.escuelaId) + path, { signal: scope.signal, ...options }),
  [school.escuelaId, scope, token])

  const showError = useCallback(error => {
    if (scope.signal.aborted) return ''
    if (error.status === 401) {
      onExpired()
      return ''
    }
    return schoolErrorMessage(error)
  }, [scope, onExpired])

  // Each school has its own component state and cancellation scope.
  useEffect(() => {
    let current = true
    const loaded = async () => {
      const lists = await Promise.allSettled([ask('/grupos'), ask('/alumnos')])
      if (!current || scope.signal.aborted) return
      if (lists.some(item => item.status === 'rejected' && item.reason.status === 401)) {
        showError(lists.find(item => item.status === 'rejected' && item.reason.status === 401).reason)
        return
      }
      setCatalog({
        grupos: lists[0].status === 'fulfilled' ? lists[0].value : {},
        alumnos: lists[1].status === 'fulfilled' ? lists[1].value : {},
      })
      setStatus({
        loading: false,
        errors: lists.flatMap((item, index) => item.status === 'rejected'
          ? [`${index ? 'Alumnos' : 'Grupos'}: ${schoolErrorMessage(item.reason)}`] : []),
      })
    }
    loaded()
    return () => { current = false }
  }, [ask, scope, showError, operation.saved])

  const groups = entries(catalog.grupos).sort(byName)
  const students = entries(catalog.alumnos).filter(([id, student]) =>
    (!group || student.idGrupo === group) &&
    (!query.trim() || `${student.nombre ?? ''} ${id}`.toLocaleLowerCase('es').includes(query.trim().toLocaleLowerCase('es')))
  ).sort(byName)

  async function save(event, type) {
    event.preventDefault()
    const form = event.currentTarget
    const data = new FormData(form)
    const id = data.get('id').trim()
    const nombre = data.get('nombre').trim()
    if (!id || !nombre || operation.loading) return
    setOperation(previous => ({ ...previous, loading: true, message: '' }))
    try {
      await ask(`/${type}/${pathSegment(id)}`, {
        method: 'PUT',
        body: type === 'alumnos' ? { nombre, grupoId: data.get('group') } : { nombre },
      })
      if (scope.signal.aborted) return
      form.reset()
      setOperation(previous => ({ loading: false, message: 'Cambios guardados.', saved: (previous.saved ?? 0) + 1 }))
    } catch (error) {
      const message = showError(error)
      if (!scope.signal.aborted) setOperation(previous => ({ ...previous, loading: false, message }))
    }
  }

  async function download(type) {
    if (operation.loading) return
    setOperation(previous => ({ ...previous, loading: true, message: '' }))
    try {
      const search = type === 'alumnos' && group ? `?${new URLSearchParams({ grupoId: group })}` : ''
      const file = await ask(`/${type}/exportacion${search}`, { csv: true })
      if (scope.signal.aborted) return
      const link = document.createElement('a')
      const url = URL.createObjectURL(file)
      link.href = url
      link.download = `${type}-${school.escuelaId.replace(/[^\w-]/g, '-')}.csv`
      link.click()
      window.setTimeout(() => URL.revokeObjectURL(url), 1000)
      setOperation(previous => ({ ...previous, loading: false, message: 'Descarga preparada.' }))
    } catch (error) {
      const message = showError(error)
      if (!scope.signal.aborted) setOperation(previous => ({ ...previous, loading: false, message }))
    }
  }

  return (
    <div className="space-y-5">
      <p className="sr-only" role="status">Plantel activo {school.nombre}</p>
      {status.errors.map(error => <p key={error} className="app-card p-4" role="alert">{error}</p>)}
      {status.loading ? <p role="status">Cargando el contexto escolar…</p> : (
        <section className="app-card space-y-4 p-5" aria-labelledby="catalog-heading">
          <h2 className="section-title" id="catalog-heading">Grupos y alumnos</h2>
          <div className="grid gap-3 sm:grid-cols-2">
            <label className="form-label">Grupo
              <select className="form-input mt-1" value={group} onChange={event => { setGroup(event.target.value); setStudentId('') }}>
                <option value="">Todos los grupos disponibles</option>
                {groups.map(([id, item]) => <option key={id} value={id}>{item.nombre ?? id}</option>)}
              </select>
            </label>
            <label className="form-label">Buscar alumno
              <input className="form-input mt-1" type="search" value={query} onChange={event => { setQuery(event.target.value); setStudentId('') }} />
            </label>
          </div>
          {students.length ? (
            <ul className="divide-y divide-[#dbe5ef]">
              {students.map(([id, student]) => (
                <li key={id} className="flex flex-wrap items-center justify-between gap-2 py-3">
                  <div>
                    <p className="font-semibold text-cae-navy">{student.nombre ?? id}</p>
                    <p className="text-sm text-cae-muted">{catalog.grupos?.[student.idGrupo]?.nombre ?? student.idGrupo}</p>
                  </div>
                  <button className="btn-secondary" type="button" aria-pressed={studentId === id} onClick={() => setStudentId(id)}>
                    Ver asistencia<span className="sr-only"> de {student.nombre ?? id}</span>
                  </button>
                </li>
              ))}
            </ul>
          ) : <p className="text-sm text-cae-muted">No hay alumnos disponibles para esta consulta.</p>}
        </section>
      )}
      {studentId && students.some(([id]) => id === studentId) && (
        <Attendance key={studentId} studentId={studentId} studentName={catalog.alumnos[studentId].nombre} ask={ask} scope={scope} showError={showError} />
      )}
      <details className="app-card space-y-4 p-5">
        <summary className="cursor-pointer font-bold text-cae-navy">Gestión y descargas sujetas a permisos del plantel</summary>
        {operation.message && <p role="status">{operation.message}</p>}
        <div className="flex flex-wrap gap-2">
          <a className="btn-secondary" href={`${import.meta.env.BASE_URL}plantillas/CAE2-Carga-Masiva-V2.xlsm`} download>
            Descargar plantilla Excel v2
          </a>
          <button type="button" className="btn-secondary" disabled={operation.loading} onClick={() => download('grupos')}>Descargar grupos CSV</button>
          <button type="button" className="btn-secondary" disabled={operation.loading} onClick={() => download('alumnos')}>Descargar alumnos CSV</button>
        </div>
        <div className="grid gap-4 sm:grid-cols-2">
          <CatalogForm title="Guardar grupo" onSubmit={event => save(event, 'grupos')} disabled={operation.loading} />
          <CatalogForm title="Guardar alumno" onSubmit={event => save(event, 'alumnos')} groups={groups} disabled={operation.loading || !groups.length} />
        </div>
      </details>
    </div>
  )
}

function CatalogForm({ title, onSubmit, disabled, groups }) {
  return (
    <form className="rounded-xl border border-[#dbe5ef] p-3" onSubmit={onSubmit}>
      <fieldset disabled={disabled} className="space-y-2">
        <legend className="mb-2 font-semibold text-cae-navy">{title}</legend>
        <label className="form-label">Identificador<input className="form-input" name="id" required /></label>
        <label className="form-label">Nombre<input className="form-input" name="nombre" required /></label>
        {groups && <label className="form-label">Grupo del alumno
          <select name="group" required className="form-input" defaultValue="">
            <option value="">Selecciona un grupo</option>
            {groups.map(([id, item]) => <option key={id} value={id}>{item.nombre ?? id}</option>)}
          </select>
        </label>}
        <button type="submit" className="btn-primary">{title}</button>
      </fieldset>
    </form>
  )
}

function Attendance({ studentId, studentName, ask, scope, showError }) {
  const [state, setState] = useState({ loading: true, records: [], message: '' })
  useEffect(() => {
    const controller = new AbortController()
    const cancel = () => controller.abort()
    scope.signal.addEventListener('abort', cancel, { once: true })
    if (scope.signal.aborted) cancel()

    ask(`/alumnos/${pathSegment(studentId)}/registros`, { signal: controller.signal })
      .then(data => {
        if (!controller.signal.aborted) setState({ loading: false, records: entries(data), message: '' })
      })
      .catch(error => {
        if (!controller.signal.aborted) setState({ loading: false, records: [], message: showError(error) })
      })
    return () => {
      cancel()
      scope.signal.removeEventListener('abort', cancel)
    }
  }, [studentId, ask, scope, showError])

  return (
    <section className="app-card space-y-3 p-5" aria-label="Asistencia del alumno">
      <h2 className="section-title">Asistencia de {studentName ?? studentId}</h2>
      {state.loading ? <p role="status">Cargando asistencia…</p>
        : state.message ? <p role="alert">{state.message}</p>
          : !state.records.length ? <p>No hay registros disponibles.</p>
            : <ul className="divide-y divide-[#dbe5ef]">
              {state.records.map(([id, record]) => (
                <li key={id} className="py-2">
                  <p>{record.fechaEscolar ?? 'Fecha sin registrar'} · {record.estado?.replaceAll('_', ' ') ?? 'Sin estado'}</p>
                  <p className="text-sm text-cae-muted">Entrada {formatTime(record.fechaHoraEntrada)} · Salida {formatTime(record.fechaHoraSalida)}</p>
                </li>
              ))}
            </ul>}
    </section>
  )
}

function formatTime(value) {
  if (!value) return '—'
  const timestamp = new Date(value)
  return Number.isNaN(timestamp.valueOf()) ? '—' : timestamp.toLocaleString('es-MX')
}

