import { Download } from 'lucide-react'

/** Small "PNG" button shown on charts; the chart instance is read lazily at click time. */
export default function ExportButton({ onClick, label = 'PNG' }: { onClick: () => void; label?: string }) {
  return (
    <button type="button" onClick={onClick} title="Export chart as image" aria-label="Export chart as image"
      className="btn-ghost !px-2 !py-1 text-[11px] gap-1">
      <Download size={12} />{label}
    </button>
  )
}
