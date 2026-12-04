import { pathSegment } from './api.js'

const text = value => String(value ?? '').trim().toLocaleLowerCase('es')
const date = value => value ? new Date(value) : null
const timeFormat = new Intl.DateTimeFormat('es-MX', { hour: '2-digit', minute: '2-digit', hourCycle: 'h23' })
const days = [
  ['lunes', 'monday'], ['martes', 'tuesday'], ['miercoles', 'wednesday'],
  ['jueves', 'thursday'], ['viernes', 'friday'],
]

function localDay(value) {
  if (!value) return ''
  const pad = number => String(number).padStart(2, '0')
  return [value.getFullYear(), pad(value.getMonth() + 1), pad(value.getDate())].join('-')
}

function validity(inicio, fin) {
  const from = date(inicio)
  const until = date(fin)
  if (!from || !until || Number.isNaN(+from) || Number.isNaN(+until) || from >= until) {
    throw new Error('Indica un inicio y un fin de vigencia válidos.')
  }
  return { inicio: from.toISOString(), fin: until.toISOString() }
}

export function toStudentDashboard(student, { grupoId, tutor, codigoAccesoTutor, registros: records,
  horarios: schedule, nombreGrupo, zonaHoraria }) {
  let formatter = timeFormat
  if (zonaHoraria) {
    try { formatter = new Intl.DateTimeFormat('es-MX', { hour: '2-digit', minute: '2-digit', hourCycle: 'h23', timeZone: zonaHoraria }) }
    catch (error) { if (!(error instanceof RangeError)) throw error }
  }
  const base = schedule.base ?? {}
  const horariosGrupo = { nombreGrupo,
    horaEntradaDefault: base.horaEntrada, horaSalidaDefault: base.horaSalida }
  for (const [day, key] of days) {
    horariosGrupo['horaEntrada.' + day] = schedule[key]?.horaEntrada
    horariosGrupo['horaSalida.' + day] = schedule[key]?.horaSalida
  }
  const readTime = value => {
    const timestamp = date(value)
    return timestamp && !Number.isNaN(+timestamp) ? formatter.format(timestamp) : ''
  }
  const recordsByDate = Object.entries(records).map(([id, record]) => ({
    idRegistro: id, fecha: record.fechaEscolar,
    horaEntrada: readTime(record.fechaHoraEntrada), horaSalida: readTime(record.fechaHoraSalida),
    tipoHorarioAutorizacion: record.tipoHorarioAutorizacion,
    horaEntradaLimite: record.horaEntradaLimite?.slice(0, 5),
    motivo: record.motivo, severidad: record.severidad,
    retardo: record.retardo, estado: record.estado === 'ENTRADA_REGISTRADA' ? 'EntradaRegistrada'
      : record.estado === 'COMPLETADO' ? 'Completado' : record.estado,
  })).sort((a, b) => String(b.fecha ?? '').localeCompare(String(a.fecha ?? '')))
  return { ...student, idGrupo: grupoId, tutor, codigoAccesoTutor, registros: recordsByDate, horariosGrupo }
}

export function createSchoolAdministrationClient(ask, showError, students, groups) {
  const studentIndex = new Map(students.map(student => [student.idAlumno, student]))
  const groupIndex = new Map(groups)
  const search = (filters = {}) => students.filter(student =>
    (!filters.idGrupo || filters.idGrupo === student.idGrupo) &&
    text(student.nombreCompleto).includes(text(filters.nombre)) &&
    text(student.iniciales).includes(text(filters.iniciales)))
  const call = async (path, options) => {
    try { return await ask(path, options) }
    catch (error) { throw new Error(showError(error)) }
  }
  return {
    async searchStudents(filters) { return search(filters) },
    async findStudent(initials) {
      const matches = students.filter(student => student.activo !== false && text(student.iniciales) === text(initials))
      if (matches.length > 1) throw new Error('Más de un alumno tiene esas iniciales. Usa una autorización por grupo o verifica el registro.')
      return matches[0]
    },
    async authorize(fields) {
      await call('/autorizaciones', { method: 'POST', empty: true, body: {
        id: crypto.randomUUID(),
        tipo: fields.tipo, motivo: fields.motivo,
        ...(fields.tipo === 'ALUMNO' ? { alumnoId: fields.alumnoId } : {}),
        ...(fields.tipo === 'GRUPO' ? { grupoId: fields.idGrupo } : {}),
        ...(fields.horaEntradaLimite ? { horaEntradaLimite: fields.horaEntradaLimite } : {}),
      } })
      return { mensaje: 'Autorización registrada correctamente.' }
    },
    async listSuspensions(filters) {
      const ids = new Set(search(filters).map(student => student.idAlumno))
      const now = new Date()
      const rows = await call('/suspensiones')
      return Object.entries(rows).flatMap(([idSuspension, row]) => {
        if (!ids.has(row.idAlumno)) return []
        const student = studentIndex.get(row.idAlumno)
        const start = date(row.fechaInicio)
        const end = date(row.fechaFin)
        const estado = !row.activo ? 'CANCELADA' : start && start > now ? 'PROGRAMADA'
          : end && end <= now ? 'FINALIZADA' : 'ACTIVA'
        if (filters.estado && filters.estado !== estado) return []
        return [{
          idSuspension, estado, severidad: row.severidad, motivoSuspencion: row.motivo,
          suspendidoPor: row.creadoPor, nombreAlumno: student.nombreCompleto,
          nombreGrupo: groupIndex.get(student.idGrupo)?.nombre, iniciales: student.iniciales,
          fechaInicioSuspencion: localDay(start), fechaFinSuspencion: end ? localDay(new Date(+end - 1)) : '',
        }]
      }).sort((a, b) => b.fechaInicioSuspencion.localeCompare(a.fechaInicioSuspencion))
    },
    createSuspension(fields) {
      const end = date(fields.fechaFinSuspencion + 'T00:00')
      end.setDate(end.getDate() + 1)
      const period = validity(fields.fechaInicioSuspencion + 'T00:00', end)
      return call('/suspensiones', { method: 'POST', empty: true, body: {
        id: crypto.randomUUID(), alumnoId: fields.idAlumno, motivo: fields.motivoSuspencion,
        severidad: fields.severidad, ...period,
      } })
    },
    cancelSuspension: id => call('/suspensiones/' + pathSegment(id), { method: 'DELETE' }),
    async studentDetail(student, signal) {
      const { grupoId, tutor, codigoAccesoTutor, registros: records, horarios: schedule } =
        await call('/alumnos/' + pathSegment(student.idAlumno) + '/detalle', { signal })
      return toStudentDashboard(student, { grupoId, tutor, codigoAccesoTutor, registros: records, horarios: schedule,
        nombreGrupo: groupIndex.get(grupoId)?.nombre })
    },
  }
}
