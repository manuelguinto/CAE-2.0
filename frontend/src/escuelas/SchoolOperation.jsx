import { useState } from 'react'
import { AdminMenuButton } from '../components/AdminFrame'
import { pathSegment } from './api'

const titles = {
  autorizaciones: 'Autorizaciones', suspensiones: 'Suspensiones',
  monitoreo: 'Monitoreo', salida: 'Salida general',
}

export default function SchoolOperation({ section, groups, students, ask, showError }) {
  const [type, setType] = useState('ALUMNO')
  const [student, setStudent] = useState('')
  const [rows, setRows] = useState([])
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')
  const [addSuspension, setAddSuspension] = useState(false)
  const monitoring = section === 'monitoreo'
  const suspension = section === 'suspensiones'
  const general = section === 'salida'
  const showStudent = suspension || (!monitoring && !general && type === 'ALUMNO')
  const showGroup = monitoring || (!suspension && !general && type === 'GRUPO')

  async function run(action) {
    if (busy) return
    setBusy(true)
    setError('')
    setMessage('')
    try {
      await action()
    } catch (failure) {
      setError(showError(failure))
    } finally {
      setBusy(false)
    }
  }

  async function loadSuspensions() {
    const data = await ask('/alumnos/' + pathSegment(student) + '/suspensiones')
    setRows(Object.entries(data))
  }

  function submit(event) {
    event.preventDefault()
    const form = event.currentTarget
    const fields = new FormData(form)
    return run(async () => {
      if (monitoring) {
        const query = new URLSearchParams({ fecha: fields.get('fecha') })
        if (fields.get('grupo')) query.set('grupoId', fields.get('grupo'))
        if (event.nativeEvent.submitter?.value !== 'csv') {
          setRows(Object.entries(await ask('/monitoreo?' + query)))
          return
        }
        const file = await ask('/monitoreo/exportacion?' + query, { csv: true })
        const url = URL.createObjectURL(file)
        const link = document.createElement('a')
        link.href = url
        link.download = 'monitoreo.csv'
        link.click()
        setTimeout(() => URL.revokeObjectURL(url), 1000)
        return
      }
      const start = new Date(fields.get('inicio'))
      const end = fields.get('fin') ? new Date(fields.get('fin')) : null
      if (end && end <= start) {
        setError('El fin debe ser posterior al inicio.')
        return
      }
      const body = {
        id: crypto.randomUUID(), inicio: start.toISOString(),
        ...(end ? { fin: end.toISOString() } : {}), motivo: fields.get('motivo').trim(),
        ...(showStudent ? { alumnoId: student } : {}),
        ...(showGroup ? { grupoId: fields.get('grupo') } : {}),
      }
      if (!suspension) body.tipo = general ? 'GENERAL' : type
      if (section === 'autorizaciones' && fields.get('horaEntradaLimite')) {
        body.horaEntradaLimite = fields.get('horaEntradaLimite')
      }
      if (general) body.id = 'salida-general-' + String(fields.get('inicio')).slice(0, 10)
      await ask(suspension ? '/suspensiones' : '/autorizaciones', { method: 'POST', body, empty: true })
      setMessage(general ? 'Salida general autorizada para este plantel.' : 'Cambio guardado.')
      if (suspension) await loadSuspensions()
    })
  }

  return (
    <section className={general ? 'space-y-4 p-5' : 'app-card overflow-hidden'}>
      {general ? <p className="rounded-2xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-900">
        La autorización se aplica al plantel activo durante el intervalo indicado.
      </p> : <header className="flex flex-wrap items-center justify-between gap-3 border-b border-[#dbe5ef] p-5 sm:p-6">
        <div>
          <h2 className="section-title">{section === 'autorizaciones' ? 'Registrar autorización' : titles[section]}</h2>
          {monitoring && <p className="mt-1 text-sm text-cae-muted">Resumen de asistencia por grupo.</p>}
        </div>
        {suspension && <button type="button" className="btn-primary"
          onClick={() => setAddSuspension(value => !value)}>{addSuspension ? 'Cerrar formulario' : 'Nueva suspensión'}</button>}
      </header>}
      <div className={general ? 'space-y-4' : 'space-y-4 p-5 sm:p-6'}>
      <form onSubmit={submit} className={suspension && addSuspension ? 'rounded-2xl border border-slate-200 bg-slate-50 p-4' : ''}>
        <fieldset disabled={busy} className="space-y-4">
          <div className="grid gap-3 sm:grid-cols-2">
            {section === 'autorizaciones' && <div className="flex flex-wrap gap-2 sm:col-span-2" aria-label="Ámbito de la autorización">
              <AdminMenuButton active={type === 'ALUMNO'} onClick={() => setType('ALUMNO')}>Alumno</AdminMenuButton>
              <AdminMenuButton active={type === 'GRUPO'} onClick={() => setType('GRUPO')}>Grupo</AdminMenuButton>
            </div>}
            {showStudent && <label className="form-label">Alumno
              <select className="form-input" required value={student} onChange={event => { setStudent(event.target.value); setRows([]) }}>
                <option value="">Selecciona un alumno</option>
                {students.map(item => <option key={item.idAlumno} value={item.idAlumno}>{item.nombreCompleto}</option>)}
              </select>
            </label>}
            {showGroup && <label className="form-label">Grupo
              <select className="form-input" name="grupo" required={!monitoring}>
                <option value="">{monitoring ? 'Todos los grupos' : 'Selecciona un grupo'}</option>
                {groups.map(([id, item]) => <option key={id} value={id}>{item.nombre ?? id}</option>)}
              </select>
            </label>}
            {monitoring ? <label className="form-label">Fecha<input className="form-input" type="date" name="fecha" required /></label> : (!suspension || addSuspension) && <>
              <label className="form-label">Inicio<input className="form-input" type="datetime-local" name="inicio" required /></label>
              <label className="form-label">Fin<input className="form-input" type="datetime-local" name="fin" required={!suspension} /></label>
              {section === 'autorizaciones' && <label className="form-label">Límite de entrada (opcional)
                <input className="form-input" type="time" name="horaEntradaLimite" />
              </label>}
              <label className="form-label sm:col-span-2">Motivo<input className="form-input" name="motivo" required /></label>
            </>}
          </div>
          {general && <label className="flex items-center gap-2 text-sm">
            <input type="checkbox" required /> Confirmo la autorización de salida para todo mi plantel.
          </label>}
          <div className="flex flex-wrap gap-2">
            {(!suspension || addSuspension) && <button type="submit" className="btn-primary">
              {monitoring ? 'Consultar' : suspension ? 'Registrar suspensión' : 'Autorizar'}
            </button>}
            {monitoring && <button type="submit" className="btn-secondary" value="csv">Descargar CSV</button>}
            {suspension && <button type="button" className="btn-secondary" disabled={!student} onClick={() => run(loadSuspensions)}>Consultar suspensiones</button>}
          </div>
        </fieldset>
      </form>
      {busy && <p role="status">Procesando solicitud.</p>}
      {error && <p role="alert">{error}</p>}
      {message && <p role="status">{message}</p>}
      {rows.length > 0 && <ul className={monitoring ? 'grid gap-3 sm:grid-cols-2 lg:grid-cols-3' : 'divide-y rounded-xl border px-4'}>
        {rows.map(([id, item]) => <li key={id} className={monitoring ? 'rounded-2xl border border-[#dbe5ef] bg-[#f7faff] p-5'
          : 'flex flex-wrap items-center justify-between gap-2 py-2'}>
          {monitoring ? <>
            <h3 className="text-lg font-black text-cae-navy">{groups.find(([key]) => key === id)?.[1].nombre ?? id}</h3>
            <p>Presentes {item.alumnosPresentes} · Retardos {item.alumnosConRetardo}</p>
          </>
            : <span>{item.motivo} · {item.activo ? 'Activa' : 'Cancelada'}</span>}
          {suspension && item.activo && <button type="button" className="btn-secondary" disabled={busy} onClick={() => run(async () => {
            await ask('/suspensiones/' + pathSegment(id), { method: 'DELETE' })
            await loadSuspensions()
          })}>Cancelar suspensión</button>}
        </li>)}
      </ul>}
      </div>
    </section>
  )
}
