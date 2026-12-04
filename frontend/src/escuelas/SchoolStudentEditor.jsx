import { useEffect, useRef, useState } from 'react'

const contactFields = [
  ['nombre', 'Nombre del tutor'], ['parentesco', 'Parentesco'], ['telefono', 'Teléfono', 'tel'],
  ['telefonoAlternativo', 'Teléfono alternativo', 'tel'], ['correo', 'Correo', 'email'],
]

function nonEmptyChanges(values, original) {
  return Object.fromEntries(Object.entries(values).filter(([key, value]) =>
    typeof value === 'string' && value.trim() && value.trim() !== (original[key] ?? '').trim()))
}

export default function SchoolStudentEditor({ id, groups, client, onClose, onSaved }) {
  const [form, setForm] = useState(null)
  const [fingerprintId, setFingerprintId] = useState(null)
  const original = useRef(null)
  const [busy, setBusy] = useState(false)
  const [notice, setNotice] = useState('')
  const [error, setError] = useState('')

  useEffect(() => {
    const controller = new AbortController()
    client.getStudent(id, controller.signal).then(student => {
      if (controller.signal.aborted) return
      const data = {
        nombre: student.nombre ?? '', grupoId: student.idGrupo ?? '',
        estado: typeof student.activo === 'boolean' ? (student.activo ? 'ACTIVO' : 'INACTIVO') : '',
        tutor: student.tutor ?? {}, codigoTutorHash: student.codigoTutorHash ?? '',
      }
      original.current = data
      setForm(data)
      setFingerprintId(student.fingerprintId ?? null)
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
    } catch (err) {
      setError(err.message || 'No se pudo completar la operación.')
    } finally {
      setBusy(false)
    }
  }

  function save(event) {
    event.preventDefault()
    const { codigoTutorHash, tutor, ...data } = form
    const changes = nonEmptyChanges(data, original.current)
    const contact = nonEmptyChanges(tutor, original.current.tutor)
    apply(async () => {
      if (Object.keys(contact).length) changes.tutor = contact
      if (Object.keys(changes).length) await client.updateStudent(id, changes)
      onSaved()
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
      {fingerprintId != null && <p className="text-sm">Identificador de huella: <strong>{fingerprintId}</strong></p>}
      <fieldset disabled={busy} className="grid gap-4 sm:grid-cols-2">
        <label className="form-label">Nombre completo
          <input className="form-input" maxLength={200} value={form.nombre}
            onChange={event => change('nombre', event.target.value)} />
        </label>
        <label className="form-label">Grupo
          <select className="form-input" value={form.grupoId} onChange={event => change('grupoId', event.target.value)}>
            <option value="">Selecciona un grupo activo</option>
            {groups.filter(group => group.activo === true || group.idGrupo === form.grupoId).map(group =>
              <option key={group.idGrupo} value={group.idGrupo}>{group.nombre ?? group.idGrupo}</option>)}
          </select>
        </label>
        <label className="form-label">Estado
          <select className="form-input" value={form.estado} onChange={event => change('estado', event.target.value)}>
            <option value="">Conservar estado</option>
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
            <div className="form-label">
              <span id="codigo-tutor-etiqueta">Código del tutor</span>
              <output aria-labelledby="codigo-tutor-etiqueta" className="form-input block min-w-32 bg-slate-50 font-mono">
                {form.codigoTutorHash || 'Sin código'}
              </output>
            </div>
            <button type="button" className="btn-secondary" onClick={generate}>Generar código</button>
          </div>
          <p className="mt-2 text-xs text-cae-muted">El código nuevo se guarda de inmediato y el anterior deja de funcionar.</p>
        </div>
      </fieldset>
      <button type="submit" className="btn-primary" disabled={busy}>Guardar cambios</button>
    </form> : !error && <p role="status">Cargando datos del alumno…</p>}
  </section>
}
