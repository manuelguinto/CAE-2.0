import assert from 'node:assert/strict'
import { fork, spawn } from 'node:child_process'
import { once } from 'node:events'
import { mkdtemp, readFile } from 'node:fs/promises'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { setTimeout as delay } from 'node:timers/promises'

const lab = fork(new URL('./portal-lab.mjs', import.meta.url), [], { stdio: ['ignore', 'ignore', 'inherit', 'ipc'] })
let edge
let socket

async function until(check, description) {
  for (let tries = 0; tries < 120; tries++) {
    const actual = await check()
    if (actual) return actual
    await delay(150)
  }
  throw new Error('No se comprobó: ' + description)
}

try {
  const { url, ids, tokens } = await Promise.race([
    once(lab, 'message').then(([fixture]) => fixture),
    once(lab, 'exit').then(() => { throw new Error('El laboratorio no inició.') }),
    delay(190000, undefined, { ref: false }).then(() => { throw new Error('Tiempo agotado al iniciar el laboratorio.') }),
  ])
  const profile = await mkdtemp(join(tmpdir(), 'cae015-edge-'))
  const executable = process.env.CAE_EDGE_EXE || 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe'
  edge = spawn(executable, ['--headless', '--disable-gpu', '--disable-background-networking', '--no-first-run',
    '--remote-debugging-port=0', '--user-data-dir=' + profile, 'about:blank'], { windowsHide: true, stdio: 'ignore' })
  let browserError
  edge.on('error', error => { browserError = error })
  const port = await until(async () => {
    if (browserError) throw browserError
    try { return (await readFile(join(profile, 'DevToolsActivePort'), 'utf8')).split(/\r?\n/)[0] } catch { return null }
  }, 'navegador')
  const pages = await (await fetch('http://127.0.0.1:' + port + '/json/list')).json()
  socket = new WebSocket(pages.find(page => page.type === 'page').webSocketDebuggerUrl)
  await new Promise((finish, reject) => { socket.onopen = finish; socket.onerror = reject })
  const pending = new Map()
  let count = 0
  socket.onmessage = event => {
    const message = JSON.parse(event.data)
    const listener = pending.get(message.id)
    if (listener) { pending.delete(message.id); listener(message) }
  }
  const call = (method, params = {}) => new Promise((finish, reject) => {
    const id = ++count
    pending.set(id, result => result.error ? reject(new Error(result.error.message)) : finish(result.result))
    socket.send(JSON.stringify({ id, method, params }))
  })
  async function evaluate(expression) {
    const value = await call('Runtime.evaluate', { expression, returnByValue: true, awaitPromise: true })
    if (value.exceptionDetails) throw new Error('Falló una interacción del navegador.')
    return value.result.value
  }
  const visible = text => evaluate('document.body.innerText.includes(' + JSON.stringify(text) + ')')
  async function signIn(token) {
    await until(() => evaluate("!!document.querySelector('#cae-token')"), 'formulario de acceso')
    await evaluate(`(()=>{const i=document.querySelector('#cae-token');i.value=${JSON.stringify(token)};i.form.requestSubmit();})()`)
    await until(() => evaluate("!!document.querySelector('#cae-school')"), 'selector de planteles')
  }
  async function select(id) {
    await evaluate(`(()=>{const select=document.querySelector('#cae-school');select.value=${JSON.stringify(id)};select.dispatchEvent(new Event('change',{bubbles:true}));})()`)
  }
  async function logout() {
    await evaluate("document.querySelector('button[title=\"Cerrar sesión\"]').click()")
    await until(() => evaluate("!!document.querySelector('#cae-token')"), 'cierre de sesión')
  }

  await call('Page.navigate', { url })
  await signIn(tokens.admin)
  assert.equal(await evaluate("document.querySelector('#cae-school').options.length"), 3)
  await select(ids.a)
  await until(() => visible('Alumno ficticio A'), 'alumno de la escuela A')
  await select(ids.b)
  await until(() => visible('Alumno ficticio B'), 'alumno de la escuela B')
  assert.equal(await visible('Alumno ficticio A'), false)
  await logout()
  assert.equal(await visible('Alumno ficticio B'), false)
  console.log('PASS React: cambio de escuela y cierre de sesión eliminan la vista anterior')

  await signIn(tokens.tutor)
  assert.equal(await evaluate("document.querySelector('#cae-school').options.length"), 2)
  await select(ids.a)
  await until(() => visible('Alumno ficticio A'), 'alumno vinculado al tutor')
  assert.equal(await visible('Alumno ficticio B'), false)
  assert.equal(await evaluate('localStorage.length + sessionStorage.length'), 0)
  await evaluate(`(()=>{document.querySelector('details').open=true;
    [...document.querySelectorAll('button')].find(button=>button.textContent.includes('Descargar alumnos CSV')).click();})()`)
  await until(() => visible('Tu acceso en este plantel no permite esta operación.'), 'exportación denegada al tutor por la API')
  console.log('PASS React: tutor solo ve escuela y alumno autorizados; credencial sin almacenamiento persistente')
} catch (error) {
  console.error(error.message)
  process.exitCode = 1
} finally {
  socket?.close()
  if (edge && edge.exitCode === null) edge.kill()
  if (lab.connected) lab.send('stop')
}

