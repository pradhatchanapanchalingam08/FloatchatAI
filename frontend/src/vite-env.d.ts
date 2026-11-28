/// <reference types="vite/client" />

interface ImportMetaEnv {
  readonly VITE_API_BASE_URL?: string
  readonly VITE_BACKEND_URL?: string
  /** 'true' shows/prefills the demo credentials on the login page (never enable in production). */
  readonly VITE_DEMO_MODE?: string
}
interface ImportMeta { readonly env: ImportMetaEnv }
