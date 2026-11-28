export default function LoadingSpinner({ label = 'Loading...' }: { label?: string }) {
  return (
    <div className="flex flex-col items-center justify-center gap-3 py-16 text-foam-500">
      <div className="relative h-10 w-10">
        <div className="absolute inset-0 rounded-full border-2 border-surge-500/20" />
        <div className="absolute inset-0 rounded-full border-2 border-transparent border-t-surge-400 animate-spin" />
      </div>
      <p className="text-sm">{label}</p>
    </div>
  )
}
