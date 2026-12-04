import { useState } from 'react'
import {
  consultarAlumnos,
  validarAcceso,
} from './api'
import Header from './components/Header'
import SchoolPortal from './escuelas/SchoolPortal'
import AccountWorkspace from './escuelas/AccountWorkspace'
import { requestSchool, schoolErrorMessage } from './escuelas/api'
import { toStudentDashboard } from './escuelas/administrationClient'
import LoginView from './components/LoginView'
import TutorDashboard from './components/TutorDashboard'
import AdminDashboard from './components/AdminDashboard'
import { nombreVisibleUsuarioSistema } from './utils/usuarioSistema'

export default function App() {
  const schoolRoute = `${import.meta.env.BASE_URL}multiinstitucion`
  const isLocal = ['127.0.0.1', 'localhost', '[::1]'].includes(window.location.hostname)
  return isLocal && window.location.pathname.replace(/\/$/, '') === schoolRoute
    ? <SchoolPortal />
    : <DemoApp />
}

function DemoApp() {
  const [session, setSession] = useState(null)
  const [alumnoTutor, setAlumnoTutor] = useState(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  async function ingresar(codigo) {
    setLoading(true)
    setError('')

    try {
      const signal = AbortSignal.timeout(45_000)
      if (/^[0-9]{6}$/.test(codigo)) {
        const portal = await requestSchool(null, '/sesiones/tutor', {
          method: 'POST', body: { codigo }, signal,
        }).catch(error => {
          if (error.status !== 401) throw error
          return null
        })
        if (portal) {
          const { idAlumno, nombreCompleto, idGrupo, nombreTutor, ...detail } = portal
          const tutor = nombreTutor ? { nombre: nombreTutor } : undefined
          setAlumnoTutor(toStudentDashboard({ idAlumno, nombreCompleto, activo: true },
            { ...detail, grupoId: idGrupo, tutor }))
          setSession({ tipoAcceso: 'TUTOR' })
          return
        }
      }
      const canonical = await requestSchool(null, '/sesiones/codigo', {
        method: 'POST', body: { codigo }, signal,
      }).catch(error => {
        if (error.status !== 401) throw error
        return null
      })
      if (canonical) {
        let school = null
        if (canonical.rol !== 'PLATAFORMA') {
          if (canonical.escuelaId && canonical.nombreEscuela) {
            school = { escuelaId: canonical.escuelaId, nombre: canonical.nombreEscuela }
          } else {
            const schools = await requestSchool(canonical.token, '/me/escuelas', { signal })
            school = schools.find(item => item.escuelaId === canonical.escuelaId)
          }
          if (!school) throw new Error('El plantel asignado no está disponible.')
        }
        setSession({ ...canonical, school, scope: new AbortController(), tipoAcceso: 'CUENTA_ESCOLAR' })
        return
      }
      const acceso = await validarAcceso(codigo, signal)

      if (!acceso?.valido) {
        setError(
          acceso?.mensaje ||
            'Código de seguridad inválido',
        )
        return
      }

      if (acceso.tipoAcceso === 'TUTOR') {
        const alumnos = await consultarAlumnos(codigo, {}, signal)
        const alumno = alumnos?.[0]

        if (!alumno) {
          setError(
            'El código es válido, pero no tiene un alumno asociado.',
          )
          return
        }

        setAlumnoTutor(alumno)
        setSession({
          ...acceso,
          codigo,
        })
        return
      }

      if (acceso.tipoAcceso === 'SISTEMA') {
        setSession({
          ...acceso,
          codigo,
        })
        return
      }

      setError('Tipo de acceso no reconocido.')

    } catch (err) {
      setError(err.name === 'TimeoutError' ? 'El servidor tardó demasiado en responder.'
        : err.status ? schoolErrorMessage(err) : err.message)
    } finally {
      setLoading(false)
    }
  }

  function salir() {
    if (session?.scope) {
      session.scope.abort()
      requestSchool(session.token, '/sesiones', { method: 'DELETE', signal: AbortSignal.timeout(5000) }).catch(() => {})
    }
    setSession(null)
    setAlumnoTutor(null)
    setError('')
  }

  return (
    <div className="min-h-screen">
      <Header
        subtitle={
          session?.tipoAcceso === 'SISTEMA'
            ? 'Administración de asistencia'
            : session?.tipoAcceso === 'CUENTA_ESCOLAR'
              ? session.school?.nombre ?? 'Administración de plataforma'
              : 'Consulta de asistencia por código de seguridad'
        }
        userLabel={
          session?.tipoAcceso === 'SISTEMA'
            ? nombreVisibleUsuarioSistema(session)
            : session?.tipoAcceso === 'TUTOR'
              ? `Bienvenido, ${alumnoTutor?.tutor?.nombre || 'Tutor'}`
              : session?.nombre ?? null
        }
        mobileWelcomeLabel={
          session?.tipoAcceso === 'TUTOR'
            ? alumnoTutor?.tutor?.nombre || 'Tutor'
            : null
        }
        onLogout={session ? salir : null}
      />

      {!session && (
        <LoginView
          onSubmit={ingresar}
          loading={loading}
          error={error}
        />
      )}

      {session?.tipoAcceso === 'TUTOR' && alumnoTutor && (
        <TutorDashboard alumno={alumnoTutor} />
      )}

      {session?.tipoAcceso === 'SISTEMA' && (
        <AdminDashboard
          codigo={session.codigo}
          usuario={session}
        />
      )}
      {session?.tipoAcceso === 'CUENTA_ESCOLAR' && <AccountWorkspace session={session} onExpired={salir} />}
    </div>
  )
}

