import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { motion } from 'framer-motion'
import { Waves, UserPlus, AlertCircle } from 'lucide-react'
import { useAuth } from '@/context/AuthContext'
import type { Role } from '@/types'

export default function RegisterPage() {
  const { register } = useAuth()
  const navigate = useNavigate()
  const [fullName, setFullName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [role, setRole] = useState<Role>('STUDENT')
  const [error, setError] = useState<string | null>(null)
  const [loading, setLoading] = useState(false)

  async function handleSubmit(e: FormEvent) {
    e.preventDefault()
    setError(null)
    setLoading(true)
    try {
      await register({ fullName, email, password, role })
      navigate('/dashboard')
    } catch (err: any) {
      setError(err?.response?.data?.message || 'Registration failed. Please try again.')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="min-h-screen flex items-center justify-center p-6">
      <motion.div
        initial={{ opacity: 0, y: 12 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.5 }}
        className="w-full max-w-sm glass-panel p-8"
      >
        <div className="flex items-center gap-2 text-surge-400 mb-6">
          <Waves size={24} />
          <span className="font-display text-lg font-semibold">FloatChat</span>
        </div>

        <p className="label-eyebrow mb-1">Get started</p>
        <h2 className="text-2xl font-display font-semibold mb-6">Create your account</h2>

        {error && (
          <div className="flex items-start gap-2 rounded-xl bg-coral-500/10 border border-coral-500/30 text-coral-400 text-sm p-3 mb-4">
            <AlertCircle size={16} className="mt-0.5 shrink-0" />
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} className="flex flex-col gap-4">
          <div>
            <label className="text-xs text-foam-500 mb-1.5 block">Full name</label>
            <input
              required
              value={fullName}
              onChange={(e) => setFullName(e.target.value)}
              className="input-field"
              placeholder="Jane Researcher"
            />
          </div>
          <div>
            <label className="text-xs text-foam-500 mb-1.5 block">Email</label>
            <input
              type="email"
              required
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
              minLength={8}
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              className="input-field"
              placeholder="At least 8 characters"
              autoComplete="new-password"
            />
            <p className="text-[11px] text-foam-500 mt-1">Use 8+ characters including a letter and a digit.</p>
          </div>
          <div>
            <label className="text-xs text-foam-500 mb-1.5 block">I am a</label>
            <select value={role} onChange={(e) => setRole(e.target.value as Role)} className="input-field">
              <option value="STUDENT">Student</option>
              <option value="RESEARCHER">Researcher</option>
            </select>
          </div>
          <button type="submit" disabled={loading} className="btn-primary mt-2">
            <UserPlus size={18} />
            {loading ? 'Creating account...' : 'Create account'}
          </button>
        </form>

        <p className="text-sm text-foam-300 mt-6 text-center">
          Already have an account?{' '}
          <Link to="/login" className="text-surge-400 hover:underline">
            Sign in
          </Link>
        </p>
      </motion.div>
    </div>
  )
}
