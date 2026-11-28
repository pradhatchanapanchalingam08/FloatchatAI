import { CircleMarker, MapContainer, Popup, TileLayer } from 'react-leaflet'
import { useTheme } from '@/context/ThemeContext'

export interface MapMarker {
  id: string
  lat: number
  lon: number
  status?: string
  popup?: React.ReactNode
}

const STATUS_COLORS: Record<string, string> = { ACTIVE: '#14B8A6', INACTIVE: '#92A9B8', RETRIEVED: '#F2B84B' }

interface Props {
  markers: MapMarker[]
  onSelect?: (id: string) => void
  selectedId?: string | null
  height?: number | string
  zoom?: number
  scrollWheelZoom?: boolean
}

/** Shared Leaflet map: theme-matched tiles, status-coloured markers, centred on the data. */
export default function FloatMapView({ markers, onSelect, selectedId, height = 360, zoom = 4, scrollWheelZoom = true }: Props) {
  const { theme } = useTheme()
  const tile = theme === 'dark' ? 'dark_all' : 'light_all'
  const center: [number, number] = markers.length
    ? [markers.reduce((s, m) => s + m.lat, 0) / markers.length, markers.reduce((s, m) => s + m.lon, 0) / markers.length]
    : [12, 80]

  return (
    <div style={{ height }} className="rounded-xl overflow-hidden border border-ink/10">
      {/* key forces a re-centre when the marker set changes substantially */}
      <MapContainer key={`${markers.length}-${theme}`} center={center} zoom={zoom} style={{ height: '100%', width: '100%' }} scrollWheelZoom={scrollWheelZoom}>
        <TileLayer attribution="&copy; OpenStreetMap contributors &copy; CARTO" url={`https://{s}.basemaps.cartocdn.com/${tile}/{z}/{x}/{y}{r}.png`} />
        {markers.map((m) => {
          const color = STATUS_COLORS[m.status ?? 'ACTIVE'] ?? '#14B8A6'
          return (
            <CircleMarker key={m.id} center={[m.lat, m.lon]} radius={m.id === selectedId ? 11 : 8}
              eventHandlers={onSelect ? { click: () => onSelect(m.id) } : undefined}
              pathOptions={{ color: m.id === selectedId ? '#fff' : color, fillColor: color, fillOpacity: 0.8, weight: 2 }}>
              {m.popup && <Popup>{m.popup}</Popup>}
            </CircleMarker>
          )
        })}
      </MapContainer>
    </div>
  )
}
