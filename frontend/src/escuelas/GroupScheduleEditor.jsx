import { useEffect, useState } from 'react'
import { pathSegment } from './api'

export default function GroupScheduleEditor({ groups, ask, showError }) {
  const [group, setGroup] = useState('')
  const [rows, setRows] = useState(null)
  const [selected, setSelected] = useState(null)
  const [revision, setRevision] = useState(0)
  const [busy, setBusy] = useState(false)
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')

  useEffect(() => {
    if (!group) return
    let current = true
    ask('/grupos/' + pathSegment(group) + '/horarios').then(data => {
      if (current) setRows(Object.entries(data))
    }).catch(failure => {
      if (current) { setRows([]); setError(showError(failure)) }
    })
    return () => { current = false }
  }, [ask, group, revision, showError])

  async function save(event) {
    event.preventDefault()
    if (busy) return
    const data = new FormData(event.currentTarget)
    setBusy(true)
    setMessage('')
    setError('')
    try {
      await ask(`/grupos/${pathSegment(group)}/horarios/${pathSegment(selected.id || data.get('id').trim())}`, {
        method: 'PUT', body: { entrada: data.get('entrada'), salida: data.get('salida') },
      })
      setMessage('Horario guardado.')
      setSelected(null)
      setRevision(value => value + 1)
    } catch (failure) {
      setError(showError(failure))
    } finally {
      setBusy(false)
    }
  }

  return <section className="space-y-4 rounded-2xl border border-slate-200 bg-slate-50 p-4">
    <h3 className="font-bold text-cae-navy">Horarios de grupo</h3>
    <label className="form-label">Grupo
      <select className="form-input" value={group} disabled={busy} onChange={event => {
        setGroup(event.target.value); setRows(null); setSelected(null); setError(''); setMessage('')
      }}>
        <option value="">Selecciona un grupo</option>
        {groups.map(([id, item]) => <option key={id} value={id}>{item.nombre ?? id}</option>)}
      </select>
    </label>
    {error && <p role="alert">{error}</p>}
    {message && <p role="status">{message}</p>}
    {group && (rows === null ? <p role="status">Cargando horarios.</p> : <>
      {rows.length === 0 ? <p>El grupo aún no tiene horarios.</p> :
        <table className="w-full text-left text-sm">
          <thead><tr>{['Horario', 'Entrada', 'Salida', 'Acciones'].map(label => <th key={label} className="p-2" scope="col">{label}</th>)}</tr></thead>
          <tbody>{rows.map(([id, row]) => <tr key={id} className="border-t">
            <td className="p-2">{id}</td><td className="p-2">{row.horaEntrada}</td><td className="p-2">{row.horaSalida}</td>
            <td className="p-2"><button className="btn-secondary" type="button" disabled={busy}
              onClick={() => setSelected({ id, ...row })}>Editar</button></td>
          </tr>)}</tbody>
        </table>}
      <button type="button" className="btn-secondary" disabled={busy} onClick={() => setSelected({})}>Agregar horario</button>
    </>)}
    {selected && <form key={selected.id ?? 'nuevo'} onSubmit={save} className="rounded-xl border bg-white p-4">
      <fieldset disabled={busy} className="grid gap-3 sm:grid-cols-2">
        <legend className="mb-2 font-semibold">{selected.id ? `Editar horario ${selected.id}` : 'Nuevo horario'}</legend>
        {!selected.id && <label className="form-label">Identificador<input className="form-input" name="id" required /></label>}
        <label className="form-label">Entrada<input className="form-input" type="time" name="entrada" defaultValue={selected.horaEntrada} required /></label>
        <label className="form-label">Salida<input className="form-input" type="time" name="salida" defaultValue={selected.horaSalida} required /></label>
        <div className="flex gap-2">
          <button type="submit" className="btn-primary">Guardar horario</button>
          <button type="button" className="btn-secondary" onClick={() => setSelected(null)}>Cancelar</button>
        </div>
      </fieldset>
    </form>}
  </section>
}
