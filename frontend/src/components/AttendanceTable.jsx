import { formatDateMask } from '../utils/dateFormat'

function statusClasses(estado) {
  if (estado === 'SalidaGeneral') {
    return 'bg-fuchsia-100 text-fuchsia-800'
  }

  if (estado === 'Completado') {
    return 'bg-emerald-100 text-emerald-700'
  }

  if (estado === 'EntradaRegistrada') {
    return 'bg-amber-100 text-amber-800'
  }

  if (estado === 'AutorizacionEntrada') {
    return 'bg-sky-100 text-sky-800'
  }

  if (estado === 'AutorizacionSalida') {
    return 'bg-rose-100 text-rose-800'
  }

  if (estado === 'AutorizacionesEntradaSalida') {
    return 'bg-violet-100 text-violet-800'
  }

  return 'bg-slate-100 text-slate-700'
}

function statusLabel(estado) {
  if (estado === 'SalidaGeneral') {
    return 'Salida General'
  }

  if (estado === 'AutorizacionEntrada') {
    return 'Autorización de entrada'
  }

  if (estado === 'AutorizacionSalida') {
    return 'Autorización de salida'
  }

  if (estado === 'AutorizacionesEntradaSalida') {
    return 'Autorizaciones de entrada y salida'
  }

  return estado || '—'
}

function statusItems(registro) {
  if (registro.estado === 'Suspendido') {
    return [
      { label: 'Suspendido', className: 'bg-rose-700 text-white' },
      { label: registro.severidad || 'Sin severidad', className: 'bg-rose-100 text-rose-900' },
    ]
  }

  const tipos = (registro.tipoHorarioAutorizacion || '')
    .split(',')
    .map((tipo) => tipo.trim())
    .filter(Boolean)

  if (tipos.length) {
    const items = tipos.map((tipo) => ({
      label: tipo === 'ENTRADA'
        ? 'Entrada autorizada' + (registro.horaEntradaLimite ? ' · hasta ' + registro.horaEntradaLimite : '')
        : 'Salida autorizada',
      className: tipo === 'ENTRADA'
        ? 'bg-sky-100 text-sky-800'
        : 'bg-rose-100 text-rose-800',
    }))

    if (tipos.includes('ENTRADA') && registro.retardo === true) {
      items.push({ label: 'RETARDO', className: 'bg-rose-700 text-white' })
    }

    return items
  }

  return [{
    label: statusLabel(registro.estado),
    className: statusClasses(registro.estado),
  }]
}

function dailyStatuses(registro) {
  const items = new Map(registro.eventos.flatMap(statusItems).map(item => [item.label, item]))
  const limites = registro.eventos.map(evento => evento.horaEntradaLimite).filter(Boolean).sort()
  if (registro.horaEntrada && limites.length && registro.horaEntrada > limites.at(-1)) {
    items.set('RETARDO', { label: 'RETARDO', className: 'bg-rose-700 text-white' })
  }
  return [...items.values()]
}

function dailyText(registro, field) {
  return [...new Set(registro.eventos.map(evento => textoAutorizacion(evento[field])).filter(Boolean))].join('\n')
}

function DayDate({ registro }) {
  const periodos = [...new Set(registro.eventos.filter(evento => evento.fechaFinSuspencion)
    .map(evento => formatDateMask(evento.fechaInicioSuspencion || registro.fecha)
      + ' ? ' + formatDateMask(evento.fechaFinSuspencion)))]
  return <>
    {formatDateMask(registro.fecha)}
    {periodos.map(periodo => <p key={periodo} className="mt-1 text-xs text-rose-800">{periodo}</p>)}
  </>
}

function celdaSuspension(isSuspension, lado = '') {
  if (!isSuspension) return ''
  return `border-y-2 border-rose-600 bg-rose-50 ${lado === 'inicio' ? 'border-l-2' : ''} ${lado === 'fin' ? 'border-r-2' : ''}`
}

function textoAutorizacion(texto) {
  return (texto || '').replace(/^(Entrada|Salida):\s*/gm, '')
}

export default function AttendanceTable({
  registros = [],
}) {
  return (
    <section className="app-card overflow-hidden">
      <div className="border-b border-[#dbe5ef] px-5 py-5 sm:px-6">
        <h3 className="section-title">Bitácora de asistencia</h3>
        <p className="mt-1 text-sm text-cae-muted">
          Entradas, salidas y autorizaciones registradas.
        </p>
      </div>

      {registros.length === 0 ? (
        <div className="px-5 py-10 text-center text-sm text-cae-muted">
          No hay registros de asistencia disponibles.
        </div>
      ) : (
        <>
          <div className="hidden overflow-x-auto md:block">
            <table className="w-full min-w-[840px] text-left text-sm">
              <thead className="bg-cae-surfaceBlue text-cae-navy">
                <tr>
                  {['Fecha', 'Entrada', 'Salida', 'Estado', 'Autorizó', 'Motivo'].map((item) => (
                    <th key={item} className="px-5 py-3 font-extrabold">
                      {item}
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody className="divide-y divide-[#e3ebf3]">
                {registros.map((registro, index) => {
                  const esSuspension = registro.eventos.some(evento => evento.estado === 'Suspendido')
                  const autoriza = dailyText(registro, 'nombreAutoriza')
                  const motivo = dailyText(registro, 'motivo')
                  const estados = dailyStatuses(registro)
                  const retardoAutorizado = estados.some(item => item.label === 'RETARDO')
                  return (
                  <tr key={`${registro.fecha}-${index}`} className={esSuspension ? 'bg-rose-50' : 'bg-white'}>
                    <td className={`px-5 py-4 font-semibold ${celdaSuspension(esSuspension, 'inicio')}`}>
                      <DayDate registro={registro} />
                    </td>
                    <td className={`px-5 py-4 ${celdaSuspension(esSuspension)}`}>
                      <div className="inline-flex min-w-24 flex-col rounded-2xl border border-[#ead6b1] bg-[#fff8e8] px-4 py-2 shadow-sm">
                        <span className="text-[10px] font-black uppercase tracking-wide text-[#aa7722]">
                          Entrada
                        </span>
                        <span className="mt-0.5 text-lg font-black text-cae-ink">
                          {registro.horaEntrada || '—'}
                        </span>
                      </div>
                    </td>
                    <td className={`px-5 py-4 ${celdaSuspension(esSuspension)}`}>
                      <div className="inline-flex min-w-24 flex-col rounded-2xl border border-[#e8c5cc] bg-[#fff1f4] px-4 py-2 shadow-sm">
                        <span className="text-[10px] font-black uppercase tracking-wide text-rose-800">
                          Salida
                        </span>
                        <span className="mt-0.5 text-lg font-black text-rose-900">
                          {registro.horaSalida || '—'}
                        </span>
                      </div>
                    </td>
                    <td className={`px-5 py-4 ${celdaSuspension(esSuspension)}`}>
                      <div className="flex flex-col items-start gap-1">
                        {estados.map((item, itemIndex) => (
                          <span key={itemIndex} className={`pill ${item.className}`}>
                            {item.label}
                          </span>
                        ))}
                      </div>
                    </td>
                    <td className={`whitespace-pre-line px-5 py-4 ${celdaSuspension(esSuspension)}`}>{autoriza || '—'}</td>
                    <td className={`whitespace-pre-line px-5 py-4 ${celdaSuspension(esSuspension, 'fin')}`}>
                      {motivo || '—'}
                      {retardoAutorizado && (
                        <span className="mt-1 block font-semibold text-rose-700">
                          Llegó en tiempo posterior a la hora autorizada.
                        </span>
                      )}
                    </td>
                  </tr>
                  )
                })}
              </tbody>
            </table>
          </div>

          <div className="space-y-3 p-4 md:hidden">
            {registros.map((registro, index) => {
              const esSuspension = registro.eventos.some(evento => evento.estado === 'Suspendido')
              const autoriza = dailyText(registro, 'nombreAutoriza')
              const motivo = dailyText(registro, 'motivo')
              const estados = dailyStatuses(registro)
              const retardoAutorizado = estados.some(item => item.label === 'RETARDO')
              return (
              <article
                key={`${registro.fecha}-${index}`}
                className={`rounded-2xl border p-4 ${esSuspension ? 'border-2 border-rose-600 bg-rose-50' : 'border-[#dbe5ef] bg-cae-surface'}`}
              >
                <div className="flex items-start justify-between gap-3">
                  <div>
                    <div className="font-black text-cae-ink"><DayDate registro={registro} /></div>
                    <div className="mt-2 grid grid-cols-2 gap-2">
                      <div className="rounded-xl border border-[#ead6b1] bg-[#fff8e8] px-3 py-2">
                        <span className="block text-[10px] font-black uppercase tracking-wide text-[#aa7722]">
                          Entrada
                        </span>
                        <span className="mt-0.5 block text-base font-black text-cae-ink">
                          {registro.horaEntrada || '—'}
                        </span>
                      </div>

                      <div className="rounded-xl border border-[#e8c5cc] bg-[#fff1f4] px-3 py-2">
                        <span className="block text-[10px] font-black uppercase tracking-wide text-rose-800">
                          Salida
                        </span>
                        <span className="mt-0.5 block text-base font-black text-rose-900">
                          {registro.horaSalida || '—'}
                        </span>
                      </div>
                    </div>
                  </div>
                  <span className="flex shrink-0 flex-col items-end gap-1">
                    {estados.map((item, itemIndex) => (
                      <span key={itemIndex} className={`pill ${item.className}`}>
                        {item.label}
                      </span>
                    ))}
                  </span>
                </div>

                {(autoriza || motivo || retardoAutorizado) && (
                  <div className="mt-3 rounded-xl bg-white p-3 text-sm">
                    <p>
                      <b>Autorizó:</b>
                      <span className="mt-1 block whitespace-pre-line">{autoriza || '—'}</span>
                    </p>
                    <p className="mt-1">
                      <b>Motivo:</b>
                      <span className="mt-1 block whitespace-pre-line">{motivo || '—'}</span>
                      {retardoAutorizado && (
                        <span className="mt-1 block font-semibold text-rose-700">
                          Llegó en tiempo posterior a la hora autorizada.
                        </span>
                      )}
                    </p>
                  </div>
                )}
              </article>
              )
            })}
          </div>
        </>
      )}
    </section>
  )
}
