export default function SchoolValidityFields({ value, onChange, id, disabled }) {
  return <div className="grid gap-3 sm:grid-cols-2">
    <label className="form-label" htmlFor={id + '-inicio'}>Inicio de vigencia
      <input id={id + '-inicio'} type="datetime-local" className="form-input" required disabled={disabled}
        value={value.inicio ?? ''} onChange={event => onChange({ ...value, inicio: event.target.value })} />
    </label>
    <label className="form-label" htmlFor={id + '-fin'}>Fin de vigencia
      <input id={id + '-fin'} type="datetime-local" className="form-input" required disabled={disabled}
        value={value.fin ?? ''} onChange={event => onChange({ ...value, fin: event.target.value })} />
    </label>
  </div>
}
