import { useEffect, useState } from 'react'

const contactFields = [
  ['nombre', 'Nombre del tutor'], ['parentesco', 'Parentesco'], ['telefono', 'Teléfono', 'tel'],
  ['telefonoAlternativo', 'Teléfono alternativo', 'tel'], ['correo', 'Correo', 'email'],
]

export default function SchoolStudentEditor({ id, groups, client, onClose, onSaved }) {
  const [form, setForm] = useState(null)
  const [busy, setBusy] = useState(false)
  const [notice, setNotice] = useState('')
  const [error, setError] = useState('')

  useEffect(() => {
    const controller = new AbortController()
    client.getStudent(id, controller.signal).then(student => {
      if (controller.signal.aborted) return
      setForm({
        nombre: student.nombre ?? '', grupoId: student.idGrupo ?? '', matricula: student.matricula ?? '',
        iniciales: student.iniciales ?? '', estado: student.activo ? 'ACTIVO' : 'INACTIVO',
        tutor: student.tutor ?? {}, codigoTutorHash: student.codigoTutorHash ?? '',
      })
    }).catch(err => {
      if (!controller.signal.aborted) setError(err.message)
    })
    return () => controller.abort()
  }, [id, client])

  function change(field, value) {
    setForm(previous => ({ ...previous, [field]: value }))
  }

  async function apply(operation) {
    setBusy(true)
    setError('')
    setNotice('')
    try {
      await operation()
      onSaved()
    } catch (err) {
      setError(err.message || 'No se pudo completar la operación.')
    } finally {
      setBusy(false)
    }
  }

  function save(event) {
    event.preventDefault()
    const { codigoTutorHash, tutor, ...data } = form
    apply(async () => {
      await client.updateStudent(id, { ...data, tutor: Object.keys(tutor).length ? tutor : null })
      setNotice('Datos del alumno guardados.')
    })
  }

  function generate() {
    apply(async () => {
      const result = await client.renewTutorCode(id)
      change('codigoTutorHash', result.codigoTutorHash)
      setNotice('Código nuevo guardado. Compártelo únicamente con el tutor.')
    })
  }

  return <section className="app-card space-y-4 p-5 sm:p-6">
    <div className="flex flex-wrap items-center justify-between gap-3">
      <h2 className="section-title">Editar alumno</h2>
      <button type="button" className="btn-secondary" disabled={busy} onClick={onClose}>Volver</button>
    </div>
    {error && <p role="alert" className="text-sm text-red-700">{error}</p>}
    {notice && <p role="status" className="text-sm text-emerald-800">{notice}</p>}
    {form ? <form onSubmit={save} className="space-y-4">
      <fieldset disabled={busy} className="grid gap-4 sm:grid-cols-2">
        <label className="form-label">Nombre completo
          <input className="form-input" required maxLength={200} value={form.nombre}
            onChange={event => change('nombre', event.target.value)} />
        </label>
        <label className="form-label">Grupo
          <select className="form-input" required value={form.grupoId} onChange={event => change('grupoId', event.target.value)}>
            <option value="">Selecciona un grupo activo</option>
            {groups.filter(group => group.activo === true || group.idGrupo === form.grupoId).map(group =>
              <option key={group.idGrupo} value={group.idGrupo}>{group.nombre ?? group.idGrupo}</option>)}
          </select>
        </label>
        <label className="form-label">Matrícula
          <input className="form-input" maxLength={48} value={form.matricula}
            onChange={event => change('matricula', event.target.value)} />
        </label>
        <label className="form-label">Iniciales
          <input className="form-input uppercase" maxLength={30} value={form.iniciales}
            onChange={event => change('iniciales', event.target.value.toUpperCase())} />
        </label>
        <label className="form-label">Estado
          <select className="form-input" value={form.estado} onChange={event => change('estado', event.target.value)}>
            <option value="ACTIVO">Activo</option>
            <option value="INACTIVO">Inactivo</option>
          </select>
        </label>
      </fieldset>
      <fieldset disabled={busy} className="grid gap-4 rounded-xl border border-slate-200 p-4 sm:grid-cols-2">
        <legend className="px-2 font-bold">Datos del tutor</legend>
        {contactFields.map(([field, label, type = 'text']) =>
          <label key={field} className="form-label">{label}
            <input className="form-input" type={type} value={form.tutor[field] ?? ''}
              onChange={event => change('tutor', { ...form.tutor, [field]: event.target.value })} />
          </label>)}
        <div className="sm:col-span-2">
          <div className="flex flex-wrap items-end gap-2">
            <label className="form-label">Código del tutor
              <input className="form-input font-mono" readOnly value={form.codigoTutorHash} placeholder="Sin código" />
            </label>
            <button type="button" className="btn-secondary" onClick={generate}>Generar código</button>
          </div>
          <p className="mt-2 text-xs text-cae-muted">El código nuevo se guarda de inmediato y el anterior deja de funcionar.</p>
        </div>
      </fieldset>
      <button type="submit" className="btn-primary" disabled={busy}>Guardar cambios</button>
    </form> : !error && <p role="status">Cargando datos del alumno…</p>}
  </section>
}
