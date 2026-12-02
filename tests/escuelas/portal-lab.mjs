import { createHash, createHmac, randomBytes } from 'node:crypto'
import { once } from 'node:events'
import { spawn } from 'node:child_process'
import { dirname, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '../..')
const endpoint = 'http://127.0.0.1:8287'
const project = 'projects/demo-cae2/databases/(default)/documents'
const key = randomBytes(32)
const nonce = randomBytes(6).toString('hex')
const ids = { a: `portal-${nonce}-a`, b: `portal-${nonce}-b`, admin: `admin-${nonce}`, tutor: `tutor-${nonce}` }
const deviceId = 'lector-ficticio'
const testReaders = process.env.CAE_LAB_DEVICE_TEST === 'true'
const references = Object.fromEntries(['a', 'b'].map(s => [
  s, createHash('sha256').update(ids[s] + '|instalacion-ficticia-cae-v2-sintetico|' + 1).digest('hex'),
]))
const children = []
let closing = false

function jsonValue(value) {
  if (typeof value === 'string') return { stringValue: value }
  if (Number.isSafeInteger(value)) return { integerValue: String(value) }
  if (typeof value === 'boolean') return { booleanValue: value }
  if (Array.isArray(value)) return { arrayValue: { values: value.map(jsonValue) } }
  throw new TypeError('Tipo no permitido en fixture.')
}

async function seed() {
  const rows = []
  const put = (path, data) => rows.push({ update: {
    name: `${project}/${path}`,
    fields: Object.fromEntries(Object.entries(data).map(([key, value]) => [key, jsonValue(value)])),
  } })
  for (const [school, label] of [[ids.a, 'A'], [ids.b, 'B']]) {
    const path = `escuelas/${school}`
    put(path, { nombre: `Escuela ficticia ${label}`, activo: true, zonaHoraria: 'America/Mexico_City' })
    put(`${path}/grupos/grp-01`, { idGrupo: 'grp-01', nombre: `Grupo ${label}`, activo: true })
    put(`${path}/alumnos/alu-01`, { idAlumno: 'alu-01', idGrupo: 'grp-01', nombre: `Alumno ficticio ${label}`, activo: true })
    put(`${path}/membresias/${ids.admin}`, { activo: true, rol: 'ADMINISTRADOR', permisos: ['IMPORTAR', 'EXPORTAR'] })
    put(`cuentas/${ids.admin}/escuelas/${school}`, { activo: true })
  }
  put(`escuelas/${ids.b}/grupos/exclusivo-b`, { idGrupo: 'exclusivo-b', nombre: 'Grupo exclusivo B', activo: true })
  for (const uid of [ids.admin, ids.tutor]) put(`cuentas/${uid}`, { activo: true })
  put(`cuentas/${ids.tutor}/escuelas/${ids.a}`, { activo: true })
  put(`escuelas/${ids.a}/membresias/${ids.tutor}`, { activo: true, rol: 'TUTOR' })
  put(`escuelas/${ids.a}/vinculosTutor/vinculo-01`, { activo: true, uid: ids.tutor, idAlumno: 'alu-01' })
  if (testReaders) {
    for (const school of ['a', 'b']) {
      const path = `escuelas/${ids[school]}`
      put(`${path}/dispositivos/${deviceId}`, { activo: true, versionCredencial: 1 })
      put(`${path}/asignacionesLector/${deviceId}:${references[school]}`, {
        activo: true, idDispositivo: deviceId, idAlumno: 'alu-01',
      })
    }
  }
  const response = await fetch(`${endpoint}/v1/${project}:commit`, {
    method: 'POST', redirect: 'error', headers: { 'Content-Type': 'application/json', Authorization: 'Bearer owner' },
    body: JSON.stringify({ writes: rows }),
  })
  if (!response.ok) throw new Error(`La carga sintética respondió HTTP ${response.status}.`)
}

function credential(uid, extra = {}) {
  const now = Math.floor(Date.now() / 1000)
  const encode = value => Buffer.from(JSON.stringify(value)).toString('base64url')
  const claim = `${encode({ alg: 'HS256', typ: 'JWT' })}.${encode({
    iss: 'cae-local-portal', aud: 'cae-local-v2', tipo: 'PERSONA', sub: uid, iat: now, exp: now + 600, ...extra,
  })}`
  return `${claim}.${createHmac('sha256', key).update(claim).digest('base64url')}`
}

function launch(command, args, cwd, env) {
  const child = spawn(command, args, { cwd, env: { ...process.env, ...env }, stdio: ['ignore', 'ignore', 'inherit'], windowsHide: true })
  children.push(child)
  child.on('error', error => { console.error(error.message); process.exitCode = 1; stop() })
  return child
}

function stop() {
  if (closing) return
  closing = true
  for (const child of children) {
    if (child.exitCode !== null) continue
    if (process.platform === 'win32') {
      spawn('taskkill.exe', ['/PID', String(child.pid), '/T', '/F'], { windowsHide: true, stdio: 'ignore' })
    } else child.kill()
  }
}

async function waitFor(url, child, validate) {
  for (let i = 0; i < 500; i++) {
    if (child.exitCode !== null || closing) throw new Error('El proceso local terminó antes de estar disponible.')
    try {
      const response = await fetch(url, { signal: AbortSignal.timeout(1500) })
      if (await validate(response)) return
    } catch {}
    await new Promise(resolve => setTimeout(resolve, 300))
  }
  throw new Error('Tiempo agotado al iniciar ' + new URL(url).port + '.')
}

try {
  await seed()
  const windows = process.platform === 'win32'
  const backend = launch(windows ? 'cmd.exe' : 'mvn',
    windows ? ['/d', '/c', 'mvn.cmd -o -q spring-boot:run'] : ['-o', '-q', 'spring-boot:run'], resolve(root, 'backend'), {
      FIRESTORE_EMULATOR_HOST: '127.0.0.1:8287', SERVER_PORT: '8383',
      CAE_AUTH_LOCAL_ENABLED: 'true', CAE_AUTH_LOCAL_ISSUER: 'cae-local-portal',
      CAE_AUTH_LOCAL_AUDIENCE: 'cae-local-v2', CAE_AUTH_LOCAL_SECRET_BASE64: key.toString('base64'),
    })
  await waitFor('http://127.0.0.1:8383/api/v2/me/escuelas', backend, response => response.status === 401)
  if (process.env.CAE_LAB_API_ONLY !== 'true') {
    const frontend = launch(process.execPath, ['node_modules/vite/bin/vite.js', '--host', '127.0.0.1', '--port', '5185', '--strictPort'],
      resolve(root, 'frontend'), { CAE_V2_API_PORT: '8383' })
    await waitFor('http://127.0.0.1:5185/multiinstitucion', frontend, response => response.ok)
  }
  process.send?.({ url: 'http://127.0.0.1:5185/multiinstitucion', ids, references, tokens: {
    admin: credential(ids.admin), tutor: credential(ids.tutor),
    ...(testReaders ? Object.fromEntries(['a', 'b'].map(s => [
      'lector' + s, credential(deviceId, { tipo: 'DISPOSITIVO', escuelaId: ids[s], versionCredencial: 1 }),
    ])) : {}),
  } })
  if (!process.send) console.log('Laboratorio en http://127.0.0.1:5185/multiinstitucion. Use la prueba automatizada para credenciales efímeras.')
  process.on('message', message => { if (message === 'stop') stop() })
  if (process.send) process.on('disconnect', stop)
  process.once('SIGINT', stop)
  process.once('SIGTERM', stop)
  await Promise.race(children.map(child => once(child, 'exit')))
} catch (error) {
  console.error(error.message)
  process.exitCode = 1
} finally {
  stop()
  if (process.connected) process.disconnect()
}




