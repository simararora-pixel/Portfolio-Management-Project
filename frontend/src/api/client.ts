import axios, { AxiosError } from 'axios'
import type { ApiError } from './types'

const TOKEN_KEY = 'finvest.token'

export const tokenStore = {
  get: (): string | null => {
    try {
      return sessionStorage.getItem(TOKEN_KEY)
    } catch {
      return null
    }
  },
  set: (t: string) => {
    try {
      sessionStorage.setItem(TOKEN_KEY, t)
    } catch {
      /* storage unavailable: token lives only in memory for this tab */
    }
  },
  clear: () => {
    try {
      sessionStorage.removeItem(TOKEN_KEY)
    } catch {
      /* ignore */
    }
  },
}

// VITE_API_URL lets a deployed frontend point at a different backend; locally Vite proxies /api.
export const api = axios.create({ baseURL: import.meta.env.VITE_API_URL ?? '' })

api.interceptors.request.use((config) => {
  const t = tokenStore.get()
  if (t && !config.url?.endsWith('/api/auth/login')) config.headers.Authorization = `Bearer ${t}`
  return config
})

let onUnauthorized: (() => void) | null = null
export function setUnauthorizedHandler(fn: () => void) {
  onUnauthorized = fn
}

api.interceptors.response.use(
  (r) => r,
  (err: AxiosError) => {
    if (err.response?.status === 401 && !err.config?.url?.endsWith('/api/auth/login')) onUnauthorized?.()
    return Promise.reject(err)
  },
)

/** Human-readable message from any API error. */
export function errorMessage(err: unknown): string {
  if (axios.isAxiosError(err)) {
    const data = err.response?.data as Partial<ApiError> | undefined
    if (data?.message) return data.message
    if (!err.response) return 'Cannot reach the server. Is the backend running on port 8080?'
    return `Request failed (${err.response.status})`
  }
  return err instanceof Error ? err.message : 'Something went wrong'
}

export function fieldErrors(err: unknown): Record<string, string> {
  if (axios.isAxiosError(err)) return (err.response?.data as Partial<ApiError>)?.fieldErrors ?? {}
  return {}
}

/** Download a file endpoint (CSV) with the auth header attached. */
export async function download(url: string, fallbackName: string) {
  const res = await api.get(url, { responseType: 'blob' })
  const cd = (res.headers['content-disposition'] as string | undefined) ?? ''
  const name = /filename="([^"]+)"/.exec(cd)?.[1] ?? fallbackName
  const href = URL.createObjectURL(res.data as Blob)
  const a = document.createElement('a')
  a.href = href
  a.download = name
  document.body.appendChild(a)
  a.click()
  a.remove()
  URL.revokeObjectURL(href)
}
