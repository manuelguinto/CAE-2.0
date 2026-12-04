import { useEffect, useState } from 'react'
import GroupStatusModule from '../components/GroupStatusModule'

export default function SchoolGroupStatus({ ask, scope, showError, revision }) {
  const [status, setStatus] = useState({ groups: [], loading: true, error: '' })
  useEffect(() => {
    const controller = new AbortController()
    const cancel = () => controller.abort()
    scope.signal.addEventListener('abort', cancel, { once: true })
    if (scope.signal.aborted) cancel()
    let busy = false

    async function load() {
      if (busy || controller.signal.aborted) return
      busy = true
      try {
        const groups = await ask('/grupos/estado-salida', { signal: controller.signal })
        if (!controller.signal.aborted) setStatus({ groups, loading: false, error: '' })
      } catch (error) {
        if (!controller.signal.aborted) setStatus({ groups: [], loading: false, error: showError(error) })
      } finally {
        busy = false
      }
    }
    const initialLoad = setTimeout(load, 0)
    const interval = setInterval(load, 60_000)
    return () => {
      clearTimeout(initialLoad)
      clearInterval(interval)
      cancel()
      scope.signal.removeEventListener('abort', cancel)
    }
  }, [ask, scope, showError, revision])
  return <GroupStatusModule grupos={status.groups} loading={status.loading} error={status.error} showEmpty />
}
