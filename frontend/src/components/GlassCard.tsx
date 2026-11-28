import React from 'react'
import clsx from 'clsx'

interface GlassCardProps extends React.HTMLAttributes<HTMLDivElement> {
  children: React.ReactNode
  padded?: boolean
}

/** The base glassmorphism surface reused by stat cards, chat bubbles, panels, etc. */
export default function GlassCard({ children, className, padded = true, ...rest }: GlassCardProps) {
  return (
    <div className={clsx('glass-panel', padded && 'p-5 sm:p-6', className)} {...rest}>
      {children}
    </div>
  )
}
