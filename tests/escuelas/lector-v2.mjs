import assert from 'node:assert/strict'
import { fork } from 'node:child_process'
import { once } from 'node:events'
import { setTimeout as delay } from 'node:timers/promises'

const lab = fork(new URL('./portal-lab.mjs', import.meta.url), [], {
  env: { ...process.env, CAE_LAB_API_ONLY: 'true', CAE_LAB_DEVICE_TEST: 'true' },
  stdio: ['ignore', 'ignore', 'inherit', 'ipc'],
})
try {
  const { ids, references, tokens } = await Promise.race([
    once(lab, 'message').then(([fixture]) => fixture),
    once(lab, 'exit').then(() => { throw new Error('El laboratorio no inició.') }),
    delay(190000, undefined, { ref: false }).then(() => { throw new Error('Tiempo de inicio agotado.') }),
  ])
  const base = 'http://127.0.0.1:8383/api/v2/escuelas'
  const payload = reference => ({
    eventoId: 'evento-ficticio-01', direccion: 'ENTRADA',
    instante: new Date().toISOString(), referenciaLector: reference,
  })
  const a = payload(references.a)
  const b = payload(references.b)
  const send = (school, token, body) => fetch(`${base}/${ids[school]}/asistencia/eventos`, {
    method: 'POST', headers: { Authorization: 'Bearer ' + token, 'Content-Type': 'application/json' },
    redirect: 'error', body: JSON.stringify(body),
  })
  assert.equal((await send('b', tokens.lectora, b)).status, 404)
  assert.equal((await send('a', tokens.lectorb, a)).status, 404)
  assert.equal((await send('a', tokens.lectora, { ...a, referenciaLector: b.referenciaLector })).status, 404)
  for (const school of ['a', 'b']) {
    const token = tokens['lector' + school]
    const body = school === 'a' ? a : b
    const first = await send(school, token, body)
    assert.equal(first.status, 200)
    const recorded = await first.json()
    assert.equal(typeof recorded.registroId, 'string')
    const repeated = await send(school, token, body)
    assert.equal(repeated.status, 200)
    assert.deepEqual(await repeated.json(), recorded)
    assert.equal((await send(school, token, { ...body, direccion: 'SALIDA' })).status, 409)
  }
  console.log('PASS REST de lector: dos escuelas, rechazos cruzados y deduplicación por institución.')
} catch (error) {
  console.error(error.message)
  process.exitCode = 1
} finally {
  if (lab.connected) lab.send('stop')
}

