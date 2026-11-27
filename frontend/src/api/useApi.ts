import { useCallback, useEffect, useState } from 'react'
import { api, errorMessage } from './client'

interface Result<T> {
  key: string | null
  data: T | null
  error: string | null
}

/**
 * GET a URL with loading / error state and a reload() function. Pass null to skip.
 * While reloading, the previous data stays visible (no flicker); `loading` is true
 * until the response for the current URL arrives.
 */
export function useApi<T>(url: string | null) {
  const [tick, setTick] = useState(0)
  const key = url === null ? null : `${url}#${tick}`
  const [result, setResult] = useState<Result<T>>({ key: null, data: null, error: null })

  useEffect(() => {
    if (url === null || key === null) return
    let cancelled = false
    api
      .get<T>(url)
      .then((r) => { if (!cancelled) setResult({ key, data: r.data, error: null }) })
      .catch((e) => { if (!cancelled) setResult((prev) => ({ key, data: prev.data, error: errorMessage(e) })) })
    return () => { cancelled = true }
  }, [url, key])

  const reload = useCallback(() => setTick((t) => t + 1), [])
  const loading = key !== null && result.key !== key
  return { data: result.data, loading, error: loading ? null : result.error, reload }
}
