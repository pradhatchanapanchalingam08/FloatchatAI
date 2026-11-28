import { Link } from 'react-router-dom'
import { Waves } from 'lucide-react'

export default function NotFoundPage() {
  return (
    <div className="min-h-screen flex flex-col items-center justify-center gap-4 text-center px-6">
      <Waves size={40} className="text-surge-400 animate-drift" />
      <h1 className="text-3xl font-display font-semibold">404 — Off the chart</h1>
      <p className="text-foam-500 max-w-sm">
        This page drifted out of range. Let's get you back to known waters.
      </p>
      <Link to="/dashboard" className="btn-primary mt-2">
        Back to Dashboard
      </Link>
    </div>
  )
}
