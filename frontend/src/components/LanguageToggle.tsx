import { Languages } from 'lucide-react'
import { useLanguage, type Language } from '@/context/LanguageContext'

const OPTIONS: { code: Language; label: string }[] = [
  { code: 'en', label: 'English' },
  { code: 'hi', label: 'हिन्दी' },
  { code: 'ta', label: 'தமிழ்' },
]

export default function LanguageToggle() {
  const { language, setLanguage } = useLanguage()
  return (
    <div className="relative group">
      <button className="btn-ghost !px-2.5 !py-2.5" aria-label="Change language">
        <Languages size={18} />
      </button>
      <div className="absolute right-0 mt-1 hidden group-hover:block group-focus-within:block z-20">
        <div className="glass-panel !rounded-xl p-1.5 w-32">
          {OPTIONS.map((opt) => (
            <button
              key={opt.code}
              onClick={() => setLanguage(opt.code)}
              className={`w-full text-left text-sm px-3 py-1.5 rounded-lg transition-colors ${
                language === opt.code ? 'bg-surge-500/20 text-surge-400' : 'hover:bg-ink/5'
              }`}
            >
              {opt.label}
            </button>
          ))}
        </div>
      </div>
    </div>
  )
}
