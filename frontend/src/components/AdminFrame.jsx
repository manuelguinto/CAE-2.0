const modules = [
  ['consulta', 'Consulta de alumnos'],
  ['registro', 'Registro Alumnos/Grupos'],
  ['autorizaciones', 'Autorizaciones'],
  ['suspensiones', 'Suspensiones'],
  ['monitoreo', 'Monitoreo'],
  ['usuarios', 'Usuarios de Sistema'],
]

const menuStyle = 'min-h-11 rounded-xl px-3 py-2.5 text-center text-sm font-extrabold transition focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-cae-navy focus-visible:ring-offset-2 sm:px-4'
const inactiveMenu = 'bg-white text-cae-navy hover:bg-cae-surfaceBlue'

export function AdminMenuButton({ active, children, ...props }) {
  return <button type="button" aria-pressed={active} {...props}
    className={`${menuStyle} ${active ? 'bg-cae-navy text-white shadow-sm' : inactiveMenu}`}>
    {children}
  </button>
}

export default function AdminFrame({ subtitle, section, onSection, onExit, exitActive, showUsers, notices, children }) {
  return <>
    <section className="app-card mb-5 border-l-4 border-l-cae-blue p-5 sm:p-6">
      <div className="flex flex-col gap-5 md:flex-row md:items-center md:justify-between">
        <div>
          <p className="text-sm font-bold uppercase tracking-[0.18em] text-[#254e78]">Módulo administrativo</p>
          <h1 className="mt-1 text-2xl font-black text-cae-navy sm:text-3xl">CAE - Control de Asistencia Escolar</h1>
          <p className="mt-2 text-sm text-cae-muted">{subtitle}</p>
        </div>
        <button type="button" onClick={onExit} disabled={exitActive}
          className="min-h-24 min-w-[220px] rounded-2xl border border-cae-navy bg-cae-navy px-6 py-4 text-left text-white shadow-sm transition enabled:hover:bg-cae-navyDark disabled:cursor-not-allowed disabled:opacity-50">
          <span className="block text-xs font-black uppercase tracking-[0.16em] opacity-80">Toda la escuela</span>
          <span className="mt-1 block text-xl font-black">{exitActive ? 'Salida general activa' : 'Salida general'}</span>
          <span className="mt-1 block text-xs opacity-80">{exitActive ? 'Ya fue autorizada hoy' : 'Autorizar salida para todos'}</span>
        </button>
      </div>
    </section>
    {notices}
    <nav aria-label="Secciones administrativas"
      className="mb-5 grid grid-cols-2 gap-2 rounded-2xl border border-[#dbe5ef] bg-white p-2 shadow-sm sm:grid-cols-3 lg:grid-cols-7">
      {modules.filter(([id]) => id !== 'usuarios' || showUsers).map(([id, title]) =>
        <AdminMenuButton key={id} active={section === id} onClick={() => onSection(id)}>{title}</AdminMenuButton>
      )}
      <a href={import.meta.env.BASE_URL + 'documentacion/guia-cae2.html'}
        target="_blank" rel="noopener" className={`flex items-center justify-center ${menuStyle} ${inactiveMenu}`}>
        Documentación web<span className="sr-only"> (abre en una pestaña nueva)</span>
      </a>
    </nav>
    {children}
  </>
}
