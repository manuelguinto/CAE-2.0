import { pathSegment } from './api.js'

const weekdays = [
  ['lunes', 'monday'], ['martes', 'tuesday'], ['miercoles', 'wednesday'],
  ['jueves', 'thursday'], ['viernes', 'friday'],
]

const schedulePath = id => '/grupos/' + pathSegment(id) + '/horarios'
const times = row => ({ entrada: row?.horaEntrada?.slice(0, 5) ?? '', salida: row?.horaSalida?.slice(0, 5) ?? '' })

function weeklyRows(week, saved = {}) {
  const rows = []
  for (const [day, key] of weekdays) {
    const entrada = week.ENTRADA[day]
    const salida = week.SALIDA[day]
    if (!entrada && !salida && !saved[key]) continue
    if (!entrada || !salida || entrada >= salida) {
      throw new Error(`Completa una entrada y salida válidas para ${day}.`)
    }
    const previous = times(saved[key] ?? saved.base)
    if (entrada !== previous.entrada || salida !== previous.salida) rows.push([key, { entrada, salida }])
  }
  return rows
}

export function createSchoolCatalogClient(ask, showError) {
  async function call(path, options) {
    try { return await ask(path, options) }
    catch (error) { throw new Error(showError(error)) }
  }

  async function writeSchedules(id, rows) {
    let count = 0
    try {
      for (const [key, body] of rows) {
        await call(schedulePath(id) + '/' + pathSegment(key), { method: 'PUT', body })
        count++
      }
    } catch (error) {
      if (count > 0) throw new Error(`Se guardaron ${count} horarios. Reintenta los pendientes. ${error.message}`)
      throw error
    }
  }

  return {
    getStudent: (id, signal) => call('/alumnos/' + pathSegment(id) + '/edicion', { signal }),
    updateStudent: (id, body) => call('/alumnos/' + pathSegment(id) + '/edicion', { method: 'PUT', body }),
    renewTutorCode: id => call('/alumnos/' + pathSegment(id) + '/codigo-tutor', { method: 'POST' }),
    download: type => call('/' + pathSegment(type) + '/exportacion', { csv: true }),
    importCsv: (type, file) => call('/' + pathSegment(type) + '/importaciones', { method: 'POST', body: file, csvUpload: true }),
    async loadSchedules(id) {
      const saved = await call(schedulePath(id))
      const ownOrBase = key => times(saved[key] ?? saved.base)
      return [
        { configurado: true, ...Object.fromEntries(weekdays.map(([day, key]) => [day, ownOrBase(key).entrada])) },
        { configurado: true, ...Object.fromEntries(weekdays.map(([day, key]) => [day, ownOrBase(key).salida])) },
      ]
    },
    async saveSchedules(id, week) {
      const saved = await call(schedulePath(id))
      await writeSchedules(id, weeklyRows(week, saved))
      return {}
    },
    async save(type, id, data) {
      if (type === 'alumnos') {
        const nombre = [data.nombre, data.apellidoPaterno, data.apellidoMaterno].filter(Boolean).join(' ')
        return await call('/alumnos/' + pathSegment(id) + '?confirmacion=true', {
          method: 'PUT', body: { nombre, grupoId: data.idGrupo, tutor: data.tutor },
        }) ?? { idAlumno: id }
      }
      const base = { entrada: data.horaEntrada, salida: data.horaSalida }
      if (!base.entrada || !base.salida || base.entrada >= base.salida) {
        throw new Error('La hora de entrada debe preceder a la salida.')
      }
      const week = Object.fromEntries((data.horarios ?? []).map(row => [row.tipoHorario, row]))
      const rows = week.ENTRADA && week.SALIDA
        ? weeklyRows(week, { base: { horaEntrada: base.entrada, horaSalida: base.salida } })
        : []
      await call('/grupos/' + pathSegment(id), { method: 'PUT', body: { nombre: data.nombre } })
      try {
        await writeSchedules(id, [['base', base], ...rows])
      } catch (error) {
        throw new Error(`El grupo quedó registrado. Vuelve a guardar para completar sus horarios. ${error.message}`)
      }
      return { idGrupo: id }
    },
  }
}
