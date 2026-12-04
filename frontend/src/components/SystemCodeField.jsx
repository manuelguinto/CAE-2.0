export default function SystemCodeField({ code, onGenerate, disabled }) {
  return <div className="space-y-1">
    <div className="flex flex-wrap items-end gap-2">
      <label className="form-label">
        Clave de acceso
        <input className="form-input font-mono" type={code ? 'text' : 'password'}
          value={code ?? ''} placeholder="••••••" readOnly autoComplete="off" />
      </label>
      <button type="button" className="btn-secondary" onClick={onGenerate} disabled={disabled}>Generar clave</button>
    </div>
    <p className="text-xs text-cae-muted">
      {code ? 'Copia la clave nueva antes de guardar. Se activará al guardar los cambios.'
        : 'La clave guardada se mantiene oculta. Usa Generar clave para reemplazarla.'}
    </p>
  </div>
}
