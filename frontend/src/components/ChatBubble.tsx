import { motion } from 'framer-motion'
import { Bot, User, TrendingUp, AlertTriangle, Sparkles } from 'lucide-react'
import type { ChatMessage } from '@/types'
import GlassCard from './GlassCard'
import ChatChartRenderer from './ChatChartRenderer'
import ChatMapPreview from './ChatMapPreview'

export default function ChatBubble({ message }: { message: ChatMessage }) {
  const isUser = message.role === 'user'

  if (isUser) {
    return (
      <motion.div initial={{ opacity: 0, x: 12 }} animate={{ opacity: 1, x: 0 }} className="flex justify-end gap-3">
        <div className="max-w-[80%] bg-surge-500/15 border border-surge-500/25 rounded-2xl rounded-tr-sm px-4 py-2.5 text-sm">
          {message.text}
        </div>
        <div className="h-8 w-8 rounded-full bg-ink/10 flex items-center justify-center shrink-0">
          <User size={16} />
        </div>
      </motion.div>
    )
  }

  const r = message.response

  return (
    <motion.div initial={{ opacity: 0, y: 10 }} animate={{ opacity: 1, y: 0 }} className="flex gap-3">
      <div className="h-8 w-8 rounded-full bg-surge-500/15 text-surge-400 flex items-center justify-center shrink-0">
        <Bot size={16} />
      </div>
      <GlassCard className="max-w-[85%] !p-4" padded={false}>
        <p className="text-sm leading-relaxed">{message.text}</p>

        {r?.insightText && (
          <div className="mt-3 flex items-start gap-2 rounded-xl bg-amber-500/10 border border-amber-500/25 px-3 py-2 text-xs text-amber-400">
            <Sparkles size={14} className="mt-0.5 shrink-0" />
            <span>{r.insightText}</span>
          </div>
        )}

        {r?.anomaly?.detected && (
          <div className="mt-2 flex items-start gap-2 rounded-xl bg-coral-500/10 border border-coral-500/25 px-3 py-2 text-xs text-coral-400">
            <AlertTriangle size={14} className="mt-0.5 shrink-0" />
            <span>
              {r.anomaly.count} anomaly point(s) detected — {r.anomaly.explanation}
            </span>
          </div>
        )}

        {r?.prediction && (
          <div className="mt-2 flex items-start gap-2 rounded-xl bg-surge-500/10 border border-surge-500/25 px-3 py-2 text-xs text-surge-400">
            <TrendingUp size={14} className="mt-0.5 shrink-0" />
            <span>Trend: {r.prediction.trend_per_year > 0 ? '+' : ''}{r.prediction.trend_per_year} / year</span>
          </div>
        )}

        {r && r.chartSeries.length > 0 && (
          <div className="mt-4">
            <ChatChartRenderer series={r.chartSeries} />
          </div>
        )}

        {r && r.mapPoints.length > 0 && <ChatMapPreview points={r.mapPoints} />}
      </GlassCard>
    </motion.div>
  )
}
