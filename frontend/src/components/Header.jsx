import { LogOutIcon } from './Icons'

export default function Header({
  subtitle = 'Consulta de asistencia por código de seguridad',
  userLabel,
  mobileWelcomeLabel,
  onLogout,
}) {
  return (
    <header className="border-b border-[#dbe5ef] bg-white/95 backdrop-blur">
      <div className="flex w-full items-center justify-between gap-3 px-4 py-3 sm:px-6 lg:px-8">
        <div className="flex min-w-0 items-center justify-start gap-3">
          <img
            src={`${import.meta.env.BASE_URL}images/LogoCAE.png`}
            alt=""
            width="1536"
            height="1024"
            className="w-20 shrink-0 object-contain sm:w-28"
          />

          <div className="min-w-0">
            <p className="text-base font-black leading-tight tracking-tight text-cae-navy sm:text-lg">
              CAE - Control de Asistencia Escolar
            </p>

            <div className="flex min-w-0 flex-wrap items-baseline gap-x-2">
              <p className="text-xs text-cae-muted sm:text-base">
                {subtitle}
              </p>
              <span className="shrink-0 text-xs font-bold text-cae-navy sm:text-sm">
                v.2.0
              </span>
            </div>
            {mobileWelcomeLabel && (
              <p className="mt-1 text-xs font-bold text-cae-navy md:hidden">
                Bienvenido, {mobileWelcomeLabel}
              </p>
            )}
          </div>
        </div>

        {onLogout && (
          <div className="flex shrink-0 items-center gap-2">
            {userLabel && (
              <span className="hidden rounded-full bg-cae-surfaceBlue px-3 py-2 text-xs font-bold text-cae-navy md:inline-flex">
                {userLabel}
              </span>
            )}

            <button
              type="button"
              onClick={onLogout}
              className="btn-navy gap-2 px-3 sm:px-4"
              title="Cerrar sesión"
            >
              <LogOutIcon />
              <span className="hidden sm:inline">Cerrar sesión</span>
            </button>
          </div>
        )}
      </div>
    </header>
  )
}
