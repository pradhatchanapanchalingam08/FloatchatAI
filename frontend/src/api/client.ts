import axios from 'axios'

const STORAGE_KEY = 'floatchat_auth'

/** Spring Boot gateway (context path /api). Proxied by Vite in dev and by nginx in Docker. */
export const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  headers: { 'Content-Type': 'application/json' },
  timeout: 60_000,
})

apiClient.interceptors.request.use((config) => {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    const token = raw ? JSON.parse(raw)?.token : null
    if (token) config.headers.Authorization = `Bearer ${token}`
  } catch {
    localStorage.removeItem(STORAGE_KEY)
  }
  return config
})

/**
 * An expired/invalid session (401 on a NON-auth call) clears the token and returns to the login page.
 * Failed logins (401 from /auth/*) must reach the form so it can show "Invalid email or password".
 */
apiClient.interceptors.response.use(
  (r) => r,
  (error) => {
    const url: string = error?.config?.url ?? ''
    if (error?.response?.status === 401 && !url.startsWith('/auth/')) {
      localStorage.removeItem(STORAGE_KEY)
      if (window.location.pathname !== '/login') window.location.assign('/login?expired=1')
    }
    return Promise.reject(error)
  },
)
