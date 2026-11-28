import { motion } from 'framer-motion'
import type { LucideIcon } from 'lucide-react'
import GlassCard from './GlassCard'

interface StatCardProps {
  label: string
  value: string | number
  icon: LucideIcon
  accent?: 'surge' | 'coral' | 'amber'
  delay?: number
}

const ACCENT_MAP = {
  surge: 'text-surge-400 bg-surge-500/10',
  coral: 'text-coral-400 bg-coral-500/10',
  amber: 'text-amber-400 bg-amber-500/10',
}

/** Professional stat card for the Dashboard's top KPI row. */
export default function StatCard({ label, value, icon: Icon, accent = 'surge', delay = 0 }: StatCardProps) {
  return (
    <motion.div
      initial={{ opacity: 0, y: 12 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.4, delay }}
    >
      <GlassCard className="flex items-center gap-4">
        <div className={`rounded-xl p-3 ${ACCENT_MAP[accent]}`}>
          <Icon size={22} strokeWidth={2} />
        </div>
        <div>
          <p className="text-2xl font-display font-semibold text-foam-50">{value}</p>
          <p className="text-sm text-foam-500">{label}</p>
        </div>
      </GlassCard>
    </motion.div>
  )
}
