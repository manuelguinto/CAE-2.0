export function agruparBitacora(registros) {
  const dias = new Map()
  for (const evento of registros) {
    const fecha = String(evento.fecha ?? '').trim().split('T')[0]
    const clave = fecha || Symbol('sin fecha')
    const dia = dias.get(clave) ?? { fecha, eventos: [], horaEntrada: '', horaSalida: '' }
    dia.eventos.push(evento)
    if (evento.horaEntrada && (!dia.horaEntrada || evento.horaEntrada < dia.horaEntrada)) {
      dia.horaEntrada = evento.horaEntrada
    }
    if (evento.horaSalida && evento.horaSalida > dia.horaSalida) dia.horaSalida = evento.horaSalida
    dias.set(clave, dia)
  }
  return [...dias.values()].sort((a, b) => b.fecha.localeCompare(a.fecha))
}
