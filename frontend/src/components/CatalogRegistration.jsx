import { useEffect, useRef, useState } from 'react'
import { guardarCatalogo, importarCatalogo, exportarAlumnos, exportarGrupos, guardarHorarioGrupo, obtenerHorariosGrupo } from '../api'
import { ExcelIcon } from './Icons'

const grupoInicial = { nombre: '', horaEntrada: '07:00', horaSalida: '14:00' }
const diasSemana = [['lunes', 'Lunes'], ['martes', 'Martes'], ['miercoles', 'Miércoles'], ['jueves', 'Jueves'], ['viernes', 'Viernes']]
const semanaInicial = tipoHorario => Object.fromEntries(
  diasSemana.map(([dia]) => [dia, tipoHorario === 'ENTRADA' ? '07:00' : '14:00']),
)
const horariosIniciales = () => ({ ENTRADA: semanaInicial('ENTRADA'), SALIDA: semanaInicial('SALIDA') })
const alumnoInicial = {
  nombre: '', apellidoPaterno: '', apellidoMaterno: '', idGrupo: '',
  tutorNombre: '', tutorParentesco: '', tutorTelefono: '', tutorTelefonoAlternativo: '', tutorCorreo: '',
}

function HorarioSemanal({ entradas, salidas, onChange }) {
  return <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-5">
    {diasSemana.map(([dia, label]) => <div key={dia} className="rounded-xl border border-slate-200 bg-white p-3">
      <p className="text-xs font-bold uppercase tracking-wide text-cae-muted">{label}</p>
      <div className="mt-2 flex items-center gap-1.5">
        <label className="sr-only" htmlFor={`entrada-${dia}`}>{label}: hora de entrada</label>
        <input id={`entrada-${dia}`} type="time" value={entradas[dia]}
          aria-label={`${label}: hora de entrada`}
          onChange={e => onChange('ENTRADA', dia, e.target.value)}
          className="min-w-0 flex-1 rounded-lg border border-slate-300 bg-white px-1.5 py-2 text-xs focus:border-cae-navy focus:outline-none focus:ring-2 focus:ring-cae-navy/20 sm:text-sm" />
        <span className="shrink-0 text-xs text-cae-muted">a</span>
        <label className="sr-only" htmlFor={`salida-${dia}`}>{label}: hora de salida</label>
        <input id={`salida-${dia}`} type="time" value={salidas[dia]}
          aria-label={`${label}: hora de salida`}
          onChange={e => onChange('SALIDA', dia, e.target.value)}
          className="min-w-0 flex-1 rounded-lg border border-slate-300 bg-white px-1.5 py-2 text-xs focus:border-cae-navy focus:outline-none focus:ring-2 focus:ring-cae-navy/20 sm:text-sm" />
      </div>
    </div>)}
  </div>
}

function Campo({ label, name, value, onChange, type = 'text', required = true, ...props }) {
  return <label className="block text-sm font-semibold text-cae-ink">
    {label}{required ? ' *' : ' (opcional)'}
    <input className="mt-2 w-full rounded-xl border border-slate-300 bg-white px-3 py-2.5 font-normal focus:border-cae-navy focus:outline-none focus:ring-2 focus:ring-cae-navy/20"
      name={name} type={type} value={value} onChange={onChange} required={required} {...props} />
  </label>
}

export default function CatalogRegistration({ codigo, grupos, onSaved, schoolClient, extraSchedules }) {
  const [vista, setVista] = useState(null)
  const [grupo, setGrupo] = useState(grupoInicial)
  const [mostrarHorarios, setMostrarHorarios] = useState(false)
  const [horarios, setHorarios] = useState(horariosIniciales)
  const [grupoHorario, setGrupoHorario] = useState('')
  const [horariosEditor, setHorariosEditor] = useState(horariosIniciales)
  const [alumno, setAlumno] = useState(alumnoInicial)
  const [tipo, setTipo] = useState('grupos')
  const [archivo, setArchivo] = useState(null)
  const [ocupado, setOcupado] = useState(false)
  const [error, setError] = useState('')
  const [detalles, setDetalles] = useState([])
  const [resultado, setResultado] = useState(null)
  const [aviso, setAviso] = useState('')
  const [descargando, setDescargando] = useState('')
  const [errorExportacion, setErrorExportacion] = useState('')
  const [mensajeExportacion, setMensajeExportacion] = useState('')
  const [scheduleReady, setScheduleReady] = useState(false)
  const pendingId = useRef(null)

  useEffect(() => {
    if (vista !== 'horarios') return
    const predeterminados = horariosIniciales()
    setHorariosEditor(predeterminados)
    if (!grupoHorario) return
    let vigente = true
    const load = schoolClient ? schoolClient.loadSchedules(grupoHorario)
      : Promise.all(['ENTRADA', 'SALIDA'].map(tipo => obtenerHorariosGrupo(grupoHorario, codigo, tipo)))
    load
      .then(([entrada, salida]) => {
        if (!vigente) return
        setHorariosEditor({
          ENTRADA: Object.fromEntries(diasSemana.map(([dia]) => [dia, entrada.configurado ? (entrada[dia] || '') : predeterminados.ENTRADA[dia]])),
          SALIDA: Object.fromEntries(diasSemana.map(([dia]) => [dia, salida.configurado ? (salida[dia] || '') : predeterminados.SALIDA[dia]])),
        })
        setScheduleReady(true)
      }).catch(err => {
      if (vigente) {
        setHorariosEditor(predeterminados)
        setError(err.message || 'No se pudo consultar el horario existente.')
      }
    })
    return () => { vigente = false }
  }, [vista, grupoHorario, codigo, schoolClient])

  async function descargarCsv(tipo) {
    setDescargando(tipo); setErrorExportacion(''); setMensajeExportacion('')
    try {
      const archivo = await (schoolClient ? schoolClient.download(tipo)
        : tipo === 'grupos' ? exportarGrupos(codigo) : exportarAlumnos(codigo))
      const nombre = schoolClient ? `${tipo}.csv` : tipo === 'grupos' ? 'grupos_horarios_CETis117.csv' : 'alumnos_CETis117.csv'
      const url = URL.createObjectURL(archivo)
      const enlace = document.createElement('a')
      enlace.href = url
      enlace.download = nombre
      document.body.appendChild(enlace)
      try {
        enlace.click()
        setMensajeExportacion(schoolClient ? `Descarga iniciada: ${nombre}.`
          : `Descarga iniciada: ${nombre}. ${tipo === 'grupos' ? 'Incluye grupos y sus horarios semanales.' : 'Incluye todos los alumnos, activos e inactivos.'}`)
      } finally {
        enlace.remove()
        // Dar tiempo al navegador para comenzar la descarga antes de liberar el blob.
        window.setTimeout(() => URL.revokeObjectURL(url), 60000)
      }
    } catch (err) {
      setErrorExportacion(err.message || 'No se pudo descargar el CSV. Intenta nuevamente.')
    } finally { setDescargando('') }
  }

  function cambiarVista(valor) {
    pendingId.current = null
    if (valor === 'horarios' && vista !== 'horarios') {
      setHorariosEditor(horariosIniciales())
      setScheduleReady(false)
    }
    if (valor === 'grupos' && vista !== 'grupos') {
      setHorarios(horariosIniciales())
    }
    setVista(valor); setError(''); setDetalles([]); setResultado(null); setAviso('')
  }
  const cambiarGrupo = e => setGrupo(actual => ({ ...actual, [e.target.name]: e.target.value }))
  const cambiarAlumno = e => setAlumno(actual => ({ ...actual, [e.target.name]: e.target.value }))

  async function guardar(event) {
    event.preventDefault()
    setOcupado(true); setError(''); setDetalles([]); setResultado(null); setAviso('')
    try {
      let response
      if (vista === 'masiva') {
        if (!archivo) throw new Error('Selecciona un archivo CSV.')
        if (archivo.size > 10 * 1024 * 1024) throw new Error('El archivo no debe superar 10 MB.')
        response = await (schoolClient ? schoolClient.importCsv(tipo, archivo) : importarCatalogo(tipo, archivo, codigo))
      } else if (vista === 'horarios') {
        if (!grupoHorario) throw new Error('Selecciona un grupo.')
        if (schoolClient && !scheduleReady) throw new Error('Espera a que se cargue el horario del grupo.')
        response = schoolClient ? await schoolClient.saveSchedules(grupoHorario, horariosEditor) : await guardarHorarioGrupo(grupoHorario, {
          horarios: ['ENTRADA', 'SALIDA'].map(tipo => ({ tipoHorario: tipo, ...horariosEditor[tipo], activo: true })),
        }, codigo)
      } else {
        const datos = vista === 'grupos' ? {
          ...grupo,
          ...(mostrarHorarios ? { horarios: ['ENTRADA', 'SALIDA'].map(tipo => ({ tipoHorario: tipo, ...horarios[tipo], activo: true })) } : {}),
        } : {
          nombre: alumno.nombre.trim(),
          apellidoPaterno: alumno.apellidoPaterno.trim(), apellidoMaterno: alumno.apellidoMaterno.trim(),
          idGrupo: alumno.idGrupo,
          tutor: { nombre: alumno.tutorNombre.trim(), parentesco: alumno.tutorParentesco.trim(),
            telefono: alumno.tutorTelefono.trim(), telefonoAlternativo: alumno.tutorTelefonoAlternativo.trim(),
            correo: alumno.tutorCorreo.trim() },
        }
        if (schoolClient) {
          pendingId.current ??= (vista === 'grupos' ? 'grupo-' : 'alumno-') + crypto.randomUUID()
          response = await schoolClient.save(vista, pendingId.current, datos)
          pendingId.current = null
        } else response = await guardarCatalogo(vista, datos, codigo)
      }
      setResultado(response)
      if (vista === 'grupos') { setGrupo(grupoInicial); setMostrarHorarios(false); setHorarios(horariosIniciales()) }
      if (vista === 'alumnos') setAlumno(alumnoInicial)
      try { await onSaved() }
      catch { setAviso('Los datos se guardaron. Actualiza la consulta para ver los cambios.') }
    } catch (err) {
      setError(err.message); setDetalles(err.detalles || [])
    } finally { setOcupado(false) }
  }

  return <section className="app-card mb-5 p-5 sm:p-6" aria-labelledby="altas-titulo">
    <div>
      <div className="flex flex-col gap-4 md:flex-row md:items-center md:justify-between">
      <div><h2 id="altas-titulo" className="text-xl font-black text-cae-navy">Altas de grupos y alumnos</h2>
        <p className="mt-1 text-sm text-cae-muted">Registra un grupo, un alumno o carga un archivo CSV.</p></div>
        <div className="flex flex-wrap gap-2 md:justify-end">
          <a href={schoolClient ? import.meta.env.BASE_URL + 'plantillas/CAE2-Carga-Masiva-V2.xlsm' : '/plantillas/CAE2-Carga-Masiva.xlsm'} download className="btn-export gap-2">
            <ExcelIcon className="h-5 w-5 shrink-0" />
            Descargar plantilla Excel (.xlsm)
          </a>
          <button type="button" className="btn-export"
            disabled={Boolean(descargando) || ocupado} onClick={() => descargarCsv('alumnos')} aria-busy={descargando === 'alumnos'}>
            <ExcelIcon className="mr-2 h-5 w-5 shrink-0" />
            {descargando === 'alumnos' ? 'Descargando…' : 'Exportar alumnos CSV'}
          </button>
          <button type="button" className="btn-export"
            disabled={Boolean(descargando) || ocupado} onClick={() => descargarCsv('grupos')} aria-busy={descargando === 'grupos'}>
            <ExcelIcon className="mr-2 h-5 w-5 shrink-0" />
            {descargando === 'grupos' ? 'Descargando…' : schoolClient ? 'Exportar grupos CSV' : 'Exportar grupos y horarios CSV'}
          </button>
        </div>
      </div>
      <nav role="tablist" aria-label="Submenú de registro de alumnos y grupos" className="mt-5 grid grid-cols-2 gap-2 rounded-2xl border border-[#dbe5ef] bg-white p-2 shadow-sm sm:grid-cols-4">
        {[['grupos', 'Alta de grupo'], ['alumnos', 'Alta de alumno'], ['masiva', 'Alta masiva'], ['horarios', 'Horarios de grupo']].map(([valor, titulo]) =>
          <button key={valor} type="button" role="tab" aria-selected={vista === valor} disabled={ocupado}
            className={`min-h-11 rounded-xl px-3 py-2.5 text-sm font-extrabold transition focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-cae-navy ${vista === valor ? 'bg-cae-navy text-white shadow-sm' : 'text-cae-navy hover:bg-cae-surfaceBlue'}`} onClick={() => cambiarVista(valor)}>{titulo}</button>)}
      </nav>
      {vista && <div className="mt-3 flex justify-end"><button type="button" className="btn-secondary" disabled={ocupado} onClick={() => cambiarVista(null)}>Cerrar sección</button></div>}
    </div>
    {errorExportacion && <p role="alert" className="mt-4 rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-800">{errorExportacion}</p>}
    {mensajeExportacion && <p role="status" className="mt-4 rounded-xl border border-emerald-200 bg-emerald-50 p-4 text-sm text-emerald-900">{mensajeExportacion}</p>}
    {vista && <form onSubmit={guardar} className="mt-6 border-t border-slate-200 pt-5">
      <fieldset disabled={ocupado}>
        {vista === 'grupos' && <>
          <div className="grid gap-4 sm:grid-cols-3">
            <Campo label="Nombre del grupo" name="nombre" placeholder="Ej. 1° A" value={grupo.nombre} onChange={cambiarGrupo} />
            <Campo label="Hora de entrada predeterminada" name="horaEntrada" type="time" required={Boolean(schoolClient)} value={grupo.horaEntrada} onChange={cambiarGrupo} />
            <Campo label="Hora de salida" name="horaSalida" type="time" value={grupo.horaSalida} onChange={cambiarGrupo} />
          </div>
          <div className="mt-5 rounded-2xl border border-slate-200 bg-slate-50 p-4">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div><h3 className="font-bold text-cae-navy">Horarios de la semana</h3>
                <p className="mt-1 text-sm text-cae-muted">Opcionales. Los días sin configurar usan la hora predeterminada correspondiente del grupo.</p></div>
              <button type="button" className="btn-secondary" aria-expanded={mostrarHorarios}
                onClick={() => setMostrarHorarios(actual => !actual)}>{mostrarHorarios ? 'No agregar horarios' : 'Agregar horarios'}</button>
            </div>
            {mostrarHorarios && <div className="mt-5">
              <HorarioSemanal entradas={horarios.ENTRADA} salidas={horarios.SALIDA}
                onChange={(tipoHorario, dia, hora) => setHorarios(actual => ({ ...actual, [tipoHorario]: { ...actual[tipoHorario], [dia]: hora } }))} />
            </div>}
          </div>
        </>}
        {vista === 'horarios' && <>
          <div className="mb-5 max-w-xl">
            <label className="block text-sm font-semibold">Grupo *<select required value={grupoHorario} onChange={e => { setScheduleReady(false); setGrupoHorario(e.target.value) }} className="mt-2 w-full rounded-xl border border-slate-300 bg-white px-3 py-2.5">
              <option value="">Selecciona un grupo</option>{grupos.map(g => <option key={g.idGrupo} value={g.idGrupo}>{g.nombre}</option>)}
            </select></label>
          </div>
          <div className="rounded-2xl border border-slate-200 bg-slate-50 p-4">
            <div className="mb-3">
              <h3 className="font-bold text-cae-navy">Horarios de la semana</h3>
              <p className="mt-1 text-sm text-cae-muted">Captura la entrada y la salida de cada día en la misma fila.</p>
            </div>
            <fieldset disabled={Boolean(schoolClient) && !scheduleReady}>
              <HorarioSemanal entradas={horariosEditor.ENTRADA} salidas={horariosEditor.SALIDA}
                onChange={(tipoHorario, dia, hora) => setHorariosEditor(actual => ({ ...actual, [tipoHorario]: { ...actual[tipoHorario], [dia]: hora } }))} />
            </fieldset>
          </div>
        </>}
        {vista === 'alumnos' && <>
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            <Campo label="Nombre(s)" name="nombre" value={alumno.nombre} onChange={cambiarAlumno} />
            <Campo label="Apellido paterno" name="apellidoPaterno" value={alumno.apellidoPaterno} onChange={cambiarAlumno} />
            <Campo label="Apellido materno" name="apellidoMaterno" value={alumno.apellidoMaterno} onChange={cambiarAlumno} />
            <label className="block text-sm font-semibold">Grupo *<select name="idGrupo" required value={alumno.idGrupo} onChange={cambiarAlumno}
              className="mt-2 w-full rounded-xl border border-slate-300 bg-white px-3 py-2.5">
              <option value="">Selecciona un grupo</option>
              {grupos.map(g => <option key={g.idGrupo} value={g.idGrupo}>{g.nombre}</option>)}
            </select></label>
          </div>
          {!grupos.length && <p className="mt-3 text-sm text-amber-800">Primero registra un grupo para poder asignarlo al alumno.</p>}
          <fieldset className="mt-6">
          <legend className="mb-4 font-bold text-cae-navy">Datos del tutor</legend>
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            <Campo label="Nombre del tutor" name="tutorNombre" value={alumno.tutorNombre} onChange={cambiarAlumno} />
            <Campo label="Parentesco" name="tutorParentesco" placeholder="Ej. Madre, padre o tutor" value={alumno.tutorParentesco} onChange={cambiarAlumno} />
            <Campo label="Teléfono" name="tutorTelefono" type="tel" value={alumno.tutorTelefono} onChange={cambiarAlumno} />
            <Campo label="Teléfono alternativo" name="tutorTelefonoAlternativo" type="tel" required={false} value={alumno.tutorTelefonoAlternativo} onChange={cambiarAlumno} />
            <Campo label="Correo" name="tutorCorreo" type="email" required={false} value={alumno.tutorCorreo} onChange={cambiarAlumno} />
          </div></fieldset>
        </>}
        {vista === 'masiva' && <div className="grid gap-4 sm:grid-cols-2">
          <label className="block text-sm font-semibold">Tipo de carga *<select value={tipo} onChange={e => { setTipo(e.target.value); setResultado(null); setError(''); setDetalles([]) }}
            className="mt-2 w-full rounded-xl border border-slate-300 bg-white px-3 py-2.5">
            <option value="grupos">Registrar grupos</option><option value="alumnos">Registrar alumnos</option>
          </select></label>
          <label className="block text-sm font-semibold">Archivo CSV *<input type="file" required accept=".csv,text/csv" onChange={e => setArchivo(e.target.files?.[0] || null)} className="mt-2 block w-full rounded-xl border border-slate-300 p-2" /></label>
          <p className="text-sm text-cae-muted sm:col-span-2">Carga primero los grupos. Usa CSV UTF-8 separado por comas, hasta 10 MB. Si hay errores de validación, no se guarda ningún registro. Los IDs existentes se actualizan. {!schoolClient && 'El CSV de grupos admite horario.lunes, horario.martes, horario.miercoles, horario.jueves, horario.viernes y horario.activo; los horarios son opcionales.'}</p>
        </div>}
        <button type="submit" className="btn-primary mt-5" disabled={ocupado || (vista === 'alumnos' && !grupos.length) || (schoolClient && vista === 'horarios' && !scheduleReady)}>
          {ocupado ? 'Guardando…' : vista === 'masiva' ? 'Validar e importar CSV' : vista === 'grupos' ? 'Guardar grupo' : vista === 'horarios' ? 'Guardar horarios' : 'Guardar alumno'}
        </button>
      </fieldset>
    </form>}
    {vista === 'horarios' && extraSchedules && <details className="mt-5">
      <summary className="cursor-pointer font-semibold">Horarios por identificador</summary>
      <div className="mt-3">{extraSchedules}</div>
    </details>}
    {error && <div role="alert" className="mt-4 rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-800">
      <p className="font-bold">{error}</p>
      {detalles.length > 0 && <div className="mt-3 max-h-72 overflow-auto"><table className="w-full text-left"><thead><tr><th className="p-2">Fila</th><th className="p-2">Campo</th><th className="p-2">Error</th></tr></thead>
        <tbody>{detalles.map((e, i) => <tr key={i} className="border-t border-red-200"><td className="p-2">{vista === 'masiva' ? e.fila : '—'}</td><td className="p-2">{e.campo || 'Registro'}</td><td className="p-2">{e.error}</td></tr>)}</tbody></table></div>}
    </div>}
    {resultado && <div role="status" className="mt-4 rounded-xl border border-emerald-200 bg-emerald-50 p-4 text-sm text-emerald-900">
      <p className="font-bold">Datos guardados correctamente</p>
      {resultado.idGrupo && <p>ID del grupo asignado: <strong>{resultado.idGrupo}</strong></p>}
      {resultado.idAlumno && <p>{schoolClient ? 'ID del alumno' : 'ID del alumno y de su huella'}: <strong>{resultado.idAlumno}</strong></p>}
      {resultado.filasProcesadas != null
        ? <p>Filas procesadas: {resultado.filasProcesadas}</p>
        : resultado.insertados != null && <p>Insertados: {resultado.insertados} · Actualizados: {resultado.actualizados} · Rechazados: {resultado.rechazados}</p>}
      {resultado.codigoTutorHash && <p className="mt-2">Código de acceso del tutor: <strong className="font-mono text-lg">{resultado.codigoTutorHash}</strong>. Compártelo únicamente con el tutor.</p>}
      {resultado.fingerprintId != null && <p>Identificador de huella en el lector: <strong>{resultado.fingerprintId}</strong>.</p>}
      {aviso && <p className="mt-2">{aviso}</p>}
    </div>}
  </section>
}
