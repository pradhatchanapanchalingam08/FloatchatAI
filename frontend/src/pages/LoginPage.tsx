import { useState, type FormEvent } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { motion } from 'framer-motion'
import { Waves, LogIn, AlertCircle } from 'lucide-react'
import { useAuth } from '@/context/AuthContext'
import DepthGauge from '@/components/DepthGauge'

export default function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const [params] = useSearchParams()
  const demo = import.meta.env.VITE_DEMO_MODE === 'true'      // demo credentials only when explicitly enabled at build time
  const [email, setEmail] = useState(demo ? 'student@floatchat.in' : '')
  const [password, setPassword] = useState(demo ? 'Password@123' : '')
  const [error, setError] = useState<string | null>(params.get('expired') ? 'Your session has expired. Please sign in again.' : null)
  const [loading, setLoading] = useState(false)

  async function handleSubmit(e: FormEvent) {
    e.preventDefault()
    setError(null)
    setLoading(true)
    try {
      await login({ email, password })
      navigate('/dashboard')
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Could not reach the server. Please try again.')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="min-h-screen flex">
      {/* ---------------- Hero (left, desktop only) ---------------- */}
      <div className="hidden lg:flex lg:w-1/2 relative overflow-hidden items-center px-16">
        <DepthGauge className="absolute left-10 top-10 bottom-10" />
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.6 }}
          className="max-w-md ml-8"
        >
          <div className="flex items-center gap-2 text-surge-400 mb-6">
            <Waves size={28} />
            <span className="font-display text-xl font-semibold">FloatChat</span>
          </div>
          <h1 className="text-4xl font-display font-semibold leading-tight text-foam-50">
            Ask the ocean a question.
          </h1>
          <p className="mt-4 text-foam-300 leading-relaxed">
            FloatChat turns natural-language questions into live ARGO float charts, maps,
            and AI-generated insights — built for SIH25040.
          </p>
          <div className="mt-8 flex flex-col gap-3 text-sm text-foam-500 font-mono">
            <p>&gt; "Show sea temperature near Chennai"</p>
            <p>&gt; "Compare Bay of Bengal temperatures, 2023 vs 2025"</p>
            <p>&gt; "Which ARGO floats are active near Chennai?"</p>
          </div>
        </motion.div>
      </div>

      {/* ---------------- Form (right) ---------------- */}
      <div className="flex-1 flex items-center justify-center p-6">
        <motion.div
          initial={{ opacity: 0, y: 12 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.5 }}
          className="w-full max-w-sm glass-panel p-8"
        >
          <div className="lg:hidden flex items-center gap-2 text-surge-400 mb-6">
            <Waves size={24} />
            <span className="font-display text-lg font-semibold">FloatChat</span>
          </div>

          <p className="label-eyebrow mb-1">Welcome back</p>
          <h2 className="text-2xl font-display font-semibold mb-6">Sign in</h2>

          {error && (
            <div className="flex items-start gap-2 rounded-xl bg-coral-500/10 border border-coral-500/30 text-coral-400 text-sm p-3 mb-4">
              <AlertCircle size={16} className="mt-0.5 shrink-0" />
              {error}
            </div>
          )}

          <form onSubmit={handleSubmit} className="flex flex-col gap-4">
            <div>
              <label className="text-xs text-foam-500 mb-1.5 block">Email</label>
              <input
                type="email"
                required
                autoComplete="username"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                className="input-field"
                placeholder="you@example.com"
              />
            </div>
            <div>
              <label className="text-xs text-foam-500 mb-1.5 block">Password</label>
              <input
                type="password"
                required
                autoComplete="current-password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                className="input-field"
                placeholder="••••••••"
              />
            </div>
            <button type="submit" disabled={loading} className="btn-primary mt-2">
              <LogIn size={18} />
              {loading ? 'Signing in...' : 'Sign in'}
            </button>
          </form>

          {demo && (
            <p className="text-xs text-foam-500 mt-5">
              Demo accounts (password <span className="font-mono text-foam-300">Password@123</span>):
              <br />admin@floatchat.in · researcher@floatchat.in · student@floatchat.in
            </p>
          )}

          <p className="text-sm text-foam-300 mt-6 text-center">
            New here?{' '}
            <Link to="/register" className="text-surge-400 hover:underline">
              Create an account
            </Link>
          </p>
        </motion.div>
      </div>
    </div>
  )
}
