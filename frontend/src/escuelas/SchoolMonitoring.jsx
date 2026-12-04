import { useMemo } from 'react'
import MonitoringModule from '../components/MonitoringModule'

const normalize = value => String(value ?? '').toLocaleLowerCase('es').trim()

export default function SchoolMonitoring({ groups, ask, showError }) {
  const schoolClient = useMemo(() => {
    async function call(path, options) {
      try {
        return await ask(path, options)
      } catch (error) {
        throw new Error(showError(error))
      }
    }
    return {
      async read(section, date, filters) {
        const data = await call('/monitoreo/detalle?' + new URLSearchParams({ fecha: date }))
        if (section === 'resumen') {
          const withStudents = data.grupos.filter(group => group.elegibles > 0)
            .sort((a, b) => b.porcentajeAsistencia - a.porcentajeAsistencia)
          return {
            alumnosRegistrados: data.grupos.reduce((sum, row) => sum + row.registrados, 0),
            alumnosFaltaron: data.faltas.length,
            alumnosConRetardo: data.retardos.length,
            alumnosSuspendidos: data.grupos.reduce((sum, row) => sum + row.suspendidos, 0),
            grupoMayorAsistencia: withStudents[0],
            grupoMenorAsistencia: withStudents.at(-1),
            suspendidosCriticos: data.suspensiones.filter(row => normalize(row.severidad) === 'critica' ||
              normalize(row.severidad) === 'crítica'),
          }
        }
        const rows = data[section].filter(row =>
          (!filters.idGrupo || row.idGrupo === filters.idGrupo) &&
          (section === 'grupos' || (normalize(row.nombre).includes(normalize(filters.nombre)) &&
            normalize(row.iniciales).includes(normalize(filters.iniciales)))))
        return section === 'suspensiones' ? rows.map(row => ({
          ...row, nombreAlumno: row.nombre, nombreGrupo: row.grupo, motivoSuspension: row.motivo, estado: 'Activa',
        })) : rows
      },
      exportReport: (tipo, fecha, filters) =>
        call('/monitoreo/excel?' + new URLSearchParams({ tipo, fecha, ...filters }), { xls: true }),
    }
  }, [ask, showError])
  return <MonitoringModule schoolClient={schoolClient}
    grupos={groups.map(([idGrupo, group]) => ({ idGrupo, nombre: group.nombre ?? idGrupo }))} />
}
