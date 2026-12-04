import { useCallback, useEffect, useMemo, useState } from 'react'
import AdminFrame from '../components/AdminFrame'
import CatalogRegistration from '../components/CatalogRegistration'
import SchoolStudentEditor from './SchoolStudentEditor'
import AdminStudents from '../components/AdminStudents'
import AuthorizationModule from '../components/AuthorizationModule'
import SuspensionsModule from '../components/SuspensionsModule'
import GeneralExitModal from '../components/GeneralExitModal'
import SchoolGroupStatus from './SchoolGroupStatus'
import TutorDashboard from '../components/TutorDashboard'
import { createSchoolAdministrationClient } from './administrationClient'
import GroupScheduleEditor from './GroupScheduleEditor'
import SchoolMonitoring from './SchoolMonitoring'
import { createSchoolCatalogClient } from './catalogClient'
import { requestSchool, schoolErrorMessage, schoolPath } from './api'

const entries = data => Object.entries(data ?? {})
const byName = (a, b) => String(a[1].nombre ?? a[0]).localeCompare(String(b[1].nombre ?? b[0]), 'es')
const emptyCatalog = { grupos: {}, alumnos: {} }

export default function SchoolWorkspace({ school, token, scope, onExpired, subtitle, usersPanel }) {
  const [catalog, setCatalog] = useState(emptyCatalog)
  const [status, setStatus] = useState({ loading: true, errors: [] })
  const [section, setSection] = useState('consulta')
  const [filters, setFilters] = useState({ idGrupo: '', nombre: '', iniciales: '' })
  const [applied, setApplied] = useState(filters)
  const [exitOpen, setExitOpen] = useState(false)
  const [exitBusy, setExitBusy] = useState(false)
  const [exitMessage, setExitMessage] = useState('')
  const [groupStatusRevision, setGroupStatusRevision] = useState(0)
  const [studentId, setStudentId] = useState('')
  const [editingId, setEditingId] = useState('')
  const [studentNotice, setStudentNotice] = useState('')
  const [revision, setRevision] = useState(0)

  const ask = useCallback((path, options = {}) =>
    requestSchool(token, schoolPath(school.escuelaId) + path, { signal: scope.signal, ...options }),
  [school.escuelaId, scope, token])

  const showError = useCallback(error => {
    if (scope.signal.aborted) return ''
    if (error.status === 401) {
      onExpired()
      return ''
    }
    return schoolErrorMessage(error)
  }, [scope, onExpired])

  // Each school has its own component state and cancellation scope.
  useEffect(() => {
    let current = true
    const loaded = async () => {
      try {
        const result = await ask('/catalogo')
        if (!current || scope.signal.aborted) return
        setCatalog(result)
        setStatus({ loading: false, errors: [] })
      } catch (error) {
        if (!current || scope.signal.aborted) return
        const message = showError(error)
        setStatus({ loading: false, errors: message ? [message] : [] })
      }
    }
    const initialLoad = setTimeout(loaded, 0)
    return () => {
      clearTimeout(initialLoad)
      current = false
    }
  }, [ask, scope, showError, revision])

  const groups = useMemo(() => entries(catalog.grupos).sort(byName), [catalog.grupos])
  const studentList = useMemo(() => entries(catalog.alumnos).sort(byName).map(([idAlumno, item]) => {
    const nombreCompleto = item.nombre ?? idAlumno
    return { ...item, idAlumno, nombreCompleto,
      iniciales: (String(item.iniciales ?? '').trim() || nombreCompleto.trim().split(/\s+/).map(word => word[0]).join('')).toUpperCase() }
  }), [catalog.alumnos])
  const students = useMemo(() => studentList.filter(student =>
    (!applied.idGrupo || student.idGrupo === applied.idGrupo) &&
    student.nombreCompleto.toLocaleLowerCase('es').includes(applied.nombre.trim().toLocaleLowerCase('es')) &&
    student.iniciales.includes(applied.iniciales.trim().toUpperCase())
  ), [studentList, applied])
  const catalogClient = useMemo(() => createSchoolCatalogClient(ask, showError), [ask, showError])
  const schoolGroups = groups.map(([idGrupo, group]) => ({ ...group, idGrupo }))

  const adminClient = useMemo(() => createSchoolAdministrationClient(ask, showError, studentList, groups),
    [ask, showError, studentList, groups])
  const actor = { nombre: subtitle ?? school.nombre }
  const selected = students.find(student => student.idAlumno === studentId)

  async function authorize(fields) {
    const result = await adminClient.authorize(fields)
    setGroupStatusRevision(value => value + 1)
    return result
  }

  async function confirmExit(fields) {
    setExitBusy(true)
    try {
      const result = await authorize(fields)
      setExitMessage(result.mensaje)
      setExitOpen(false)
    } finally {
      setExitBusy(false)
    }
  }

  if (editingId) return <SchoolStudentEditor key={editingId} id={editingId} groups={schoolGroups}
    client={catalogClient} onClose={() => setEditingId('')} onSaved={() => {
      setEditingId('')
      setStudentId('')
      setSection('consulta')
      setStudentNotice('La información del alumno se actualizó correctamente.')
      setRevision(value => value + 1)
    }} />

  if (selected) return <>
    <button type="button" className="btn-secondary" onClick={() => setStudentId('')}>Volver a administración</button>
    <button type="button" className="btn-secondary ml-2" onClick={() => {
      setStudentNotice('')
      setEditingId(selected.idAlumno)
    }}>Editar alumno</button>
    <Attendance key={selected.idAlumno} student={selected} client={adminClient} scope={scope} />
  </>

  return (
    <AdminFrame subtitle={subtitle ?? school.nombre} section={section} onSection={setSection}
      showUsers={Boolean(usersPanel)} onExit={() => setExitOpen(true)}
      notices={<>
        {status.errors.map(error => <p key={error} className="app-card mb-5 p-4" role="alert">{error}</p>)}
        {section === 'consulta' && studentNotice && <p role="status" className="mb-5 rounded-2xl border border-emerald-200 bg-emerald-50 px-5 py-4 text-sm font-semibold text-emerald-700">{studentNotice}</p>}
        {exitMessage && <p className="mb-5 rounded-2xl border border-emerald-200 bg-emerald-50 px-5 py-4 text-sm font-semibold text-emerald-700" role="status">{exitMessage}</p>}
      </>}>
      {section === 'consulta' && (
        <section aria-label="Consulta de alumnos" className="space-y-5">
          <AdminStudents alumnos={students} grupos={groups.map(([idGrupo, item]) => ({ idGrupo, nombre: item.nombre ?? idGrupo }))}
            filtros={filters} setFiltros={setFilters} loading={status.loading}
            onSearch={() => { setApplied({ ...filters }); setStudentId('') }}
            onViewStudent={student => setStudentId(student.idAlumno)}
            onEditStudent={student => {
              setStudentNotice('')
              setEditingId(student.idAlumno)
            }} />
          <SchoolGroupStatus ask={ask} scope={scope} showError={showError} revision={groupStatusRevision + revision} />
        </section>
      )}
      {section === 'registro' && <CatalogRegistration grupos={schoolGroups} schoolClient={catalogClient}
        onSaved={() => setRevision(value => value + 1)}
        extraSchedules={<GroupScheduleEditor groups={groups} ask={ask} showError={showError} />} />}
      {section === 'usuarios' && usersPanel}
      {section === 'monitoreo' && <SchoolMonitoring groups={groups} ask={ask} showError={showError} />}
      {section === 'autorizaciones' && <AuthorizationModule schoolMode usuario={actor} grupos={schoolGroups}
        searchStudent={adminClient.findStudent} createAuthorization={authorize} />}
      {section === 'suspensiones' && <SuspensionsModule grupos={schoolGroups} schoolClient={adminClient} />}
      <GeneralExitModal schoolMode open={exitOpen} onClose={() => setExitOpen(false)}
        usuario={actor} loading={exitBusy} onConfirm={confirmExit} />
    </AdminFrame>
  )
}

function Attendance({ student, client, scope }) {
  const [state, setState] = useState({ loading: true, alumno: null, message: '' })
  useEffect(() => {
    const controller = new AbortController()
    const cancel = () => controller.abort()
    scope.signal.addEventListener('abort', cancel, { once: true })
    if (scope.signal.aborted) cancel()
    client.studentDetail(student, controller.signal).then(alumno => {
      if (!controller.signal.aborted) setState({ loading: false, alumno, message: '' })
    }).catch(error => {
      if (!controller.signal.aborted) setState({ loading: false, alumno: null, message: error.message })
    })
    return () => {
      cancel()
      scope.signal.removeEventListener('abort', cancel)
    }
  }, [client, student, scope])
  if (state.loading) return <p role="status">Cargando asistencia.</p>
  if (state.message) return <p role="alert">{state.message}</p>
  return state.alumno && <TutorDashboard alumno={state.alumno} schoolView />
}
