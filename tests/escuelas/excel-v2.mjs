import { fork, spawn } from 'node:child_process'
import { once } from 'node:events'
import { mkdtemp } from 'node:fs/promises'
import { tmpdir } from 'node:os'
import { dirname, join, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'
import { setTimeout as delay } from 'node:timers/promises'

const directory = dirname(fileURLToPath(import.meta.url))
const lab = fork(new URL('./portal-lab.mjs', import.meta.url), [], {
  env: { ...process.env, CAE_LAB_API_ONLY: 'true' }, stdio: ['ignore', 'ignore', 'inherit', 'ipc'],
})
try {
  const { ids, tokens } = await Promise.race([
    once(lab, 'message').then(([fixture]) => fixture),
    once(lab, 'exit').then(() => { throw new Error('El laboratorio no inició.') }),
    delay(190000, undefined, { ref: false }).then(() => { throw new Error('Tiempo agotado al iniciar el laboratorio.') }),
  ])
  const folder = await mkdtemp(join(tmpdir(), 'cae015-excel-'))
  const script = spawn('cscript.exe', ['//nologo', join(directory, 'excel-v2.vbs'),
    resolve(directory, '../../integrations/excel/vba/CaeCsvV2.bas'), folder, ids.a, ids.b], {
    env: { ...process.env, CAE_V2_EXCEL_TOKEN: tokens.admin, CAE_V2_EXCEL_TUTOR: tokens.tutor },
    windowsHide: true, stdio: 'inherit',
  })
  const [exit] = await once(script, 'exit')
  if (exit !== 0) throw new Error('Falló la prueba del módulo VBA.')
} catch (error) {
  console.error(error.message)
  process.exitCode = 1
} finally {
  if (lab.connected) lab.send('stop')
}
