/**
 * Signature visual motif: a vertical bathymetric depth scale, echoing the
 * 0-2000m profile that every ARGO float actually measures. Used in the
 * sidebar rail and the auth-page hero so the product's identity is grounded
 * in its real subject matter rather than a generic gradient accent.
 */
const TICKS = [0, 200, 500, 1000, 1500, 2000]

export default function DepthGauge({ className = '' }: { className?: string }) {
  return (
    <div className={`depth-gauge relative w-px h-full flex-shrink-0 ${className}`}>
      {TICKS.map((t, i) => (
        <div
          key={t}
          className="absolute -left-1.5 text-[10px] font-mono text-surge-400/70"
          style={{ top: `${(i / (TICKS.length - 1)) * 100}%` }}
        >
          {t}m
        </div>
      ))}
    </div>
  )
}
