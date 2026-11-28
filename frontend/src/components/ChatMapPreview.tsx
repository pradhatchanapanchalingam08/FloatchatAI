import type { MapPoint } from '@/types'
import FloatMapView from './FloatMapView'

/** Inline map inside a chat answer. */
export default function ChatMapPreview({ points }: { points: MapPoint[] }) {
  if (points.length === 0) return null
  return (
    <div className="mt-3">
      <FloatMapView height={220} zoom={4} scrollWheelZoom={false}
        markers={points.map((p) => ({
          id: p.wmoId, lat: p.lat, lon: p.lon, status: p.status,
          popup: (
            <div className="text-xs">
              <p className="font-semibold">Float {p.wmoId}</p>
              {p.value !== null && <p>Value: {p.value}</p>}
              {p.status && <p>Status: {p.status}</p>}
              {p.date && <p>Date: {p.date}</p>}
            </div>
          ),
        }))} />
    </div>
  )
}
