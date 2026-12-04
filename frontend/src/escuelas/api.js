const PREFIX = '/api/v2'

export function schoolPath(id) {
  return `/escuelas/${pathSegment(id)}`
}

export function pathSegment(id) {
  if (typeof id !== 'string' || !id || id === '.' || id === '..' || /[/\\]/.test(id)) {
    throw new Error('Identificador inválido.')
  }
  return encodeURIComponent(id)
}

const statusMessages = {
  400: 'Revisa los datos de la solicitud.',
  401: 'La sesión venció o la credencial es inválida. Vuelve a ingresar.',
  403: 'Tu acceso en este plantel no permite esta operación.',
  404: 'La escuela o el recurso no está disponible.',
  409: 'Los datos cambiaron. Actualiza la vista e intenta de nuevo.',
  429: 'Demasiados intentos. Espera unos minutos antes de volver a ingresar.',
}

export function schoolErrorMessage(error) {
  return statusMessages[error.status] ?? 'No se pudo completar la solicitud.'
}

export async function requestSchool(token, path, { signal, method = 'GET', body, csv = false, csvUpload = false, empty = false } = {}) {
  signal.throwIfAborted()
  const response = await fetch(PREFIX + path, {
    method,
    signal,
    mode: 'same-origin',
    redirect: 'error',
    cache: 'no-store',
    credentials: 'omit',
    headers: {
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      Accept: csv ? 'text/csv, application/json;q=0.5' : 'application/json',
      ...(body ? { 'Content-Type': csvUpload ? 'text/csv' : 'application/json' } : {}),
    },
    ...(body ? { body: csvUpload ? body : JSON.stringify(body) } : {}),
  })
  signal.throwIfAborted()
  if (!response.ok) {
    const error = new Error('Solicitud rechazada.')
    error.status = response.status
    throw error
  }
  if (response.status === 204 || empty) return null

  const type = response.headers.get('Content-Type')?.toLowerCase()
  if (csv ? !type?.startsWith('text/csv') : !type?.startsWith('application/json')) {
    throw new Error('Formato de respuesta inesperado.')
  }
  const result = await (csv ? response.blob() : response.json())
  signal.throwIfAborted()
  return result
}

