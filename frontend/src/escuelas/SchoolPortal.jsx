import { useCallback, useEffect, useRef, useState } from 'react'
import Header from '../components/Header'
import { requestSchool, schoolErrorMessage } from './api'
import SchoolWorkspace from './SchoolWorkspace'

export default function SchoolPortal() {
  const [session, setSession] = useState(null)
  const [schoolId, setSchoolId] = useState('')
  const [busy, setBusy] = useState(false)
  const [notice, setNotice] = useState('')
  const login = useRef()
  const schoolScope = useRef()
  const credentialInput = useRef()

  useEffect(() => () => {
    login.current?.abort()
    schoolScope.current?.abort()
  }, [])

  const endSession = useCallback((message = '') => {
    login.current?.abort()
    schoolScope.current?.abort()
    setSchoolId('')
    setSession(null)
    setBusy(false)
    setNotice(message)
  }, [])

  async function signIn(event) {
    event.preventDefault()
    if (!credentialInput.current) return
    const token = credentialInput.current.value.trim()
    credentialInput.current.value = ''
    if (!token) return
    login.current?.abort()
    const controller = new AbortController()
    login.current = controller
    setNotice('')
    setBusy(true)
    try {
      const schools = await requestSchool(token, '/me/escuelas', { signal: controller.signal })
      if (!Array.isArray(schools) || schools.some(school =>
        typeof school?.escuelaId !== 'string' || typeof school?.nombre !== 'string'
      )) throw new Error('Respuesta inválida.')
      if (!schools.length) {
        setNotice('Esta cuenta no tiene planteles activos.')
        return
      }
      setSession({ token, schools })
    } catch (error) {
      if (!controller.signal.aborted) setNotice(schoolErrorMessage(error))
    } finally {
      if (!controller.signal.aborted) {
        login.current = undefined
        setBusy(false)
      }
    }
  }

  function selectSchool(value) {
    if (value === schoolId || (value && !session.schools.some(school => school.escuelaId === value))) return
    schoolScope.current?.abort()
    schoolScope.current = value ? new AbortController() : undefined
    setSchoolId(value)
  }

  const school = session?.schools.find(entry => entry.escuelaId === schoolId)

  return (
    <>
      <Header
        subtitle={school ? `Plantel activo: ${school.nombre}` : 'Portal multiinstitución'}
        onLogout={session ? () => endSession() : null}
      />
      <main className="mx-auto max-w-6xl space-y-5 px-4 py-6 sm:px-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h1 className="text-2xl font-black text-cae-navy">Portal multiinstitución</h1>
          <a href={import.meta.env.BASE_URL} className="btn-secondary">Volver a la demo</a>
        </div>
        {notice && <p className="app-card p-4 text-sm" role="status">{notice}</p>}
        {session ? (
          <>
            <div className="app-card p-5">
              <label htmlFor="cae-school" className="form-label">Plantel</label>
              <select id="cae-school" className="form-input sm:max-w-md" value={schoolId} onChange={event => selectSchool(event.target.value)}>
                <option value="">Selecciona un plantel</option>
                {session.schools.map(entry => <option key={entry.escuelaId} value={entry.escuelaId}>{entry.nombre}</option>)}
              </select>
            </div>
            {school && <SchoolWorkspace
              key={school.escuelaId}
              school={school}
              token={session.token}
              scope={schoolScope.current}
              onExpired={() => endSession('La sesión venció. Ingresa una credencial vigente.')}
            />}
          </>
        ) : (
          <form className="app-card max-w-lg space-y-4 p-5" onSubmit={signIn} autoComplete="off">
            <p className="text-sm text-cae-muted">Usa una credencial temporal emitida para el entorno local de pruebas.</p>
            <div>
              <label htmlFor="cae-token" className="form-label">Credencial temporal</label>
              <input id="cae-token" ref={credentialInput} type="password" className="form-input" autoComplete="off" required disabled={busy} />
            </div>
            <button className="btn-primary" disabled={busy}>{busy ? 'Validando…' : 'Ingresar'}</button>
          </form>
        )}
      </main>
    </>
  )
}
