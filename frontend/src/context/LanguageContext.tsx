import React, { createContext, useCallback, useContext, useState } from 'react'

export type Language = 'en' | 'hi' | 'ta'
interface LanguageContextValue { language: Language; setLanguage: (l: Language) => void; labels: Record<string, string> }
const STORAGE_KEY = 'floatchat_lang'

/** Static UI chrome. AI answers are localised server-side (ai-service/app/i18n.py). */
const DICTIONARY: Record<Language, Record<string, string>> = {
  en: { dashboard: 'Dashboard', chat: 'AI Chat', explorer: 'Explorer', map: 'Map', reports: 'Reports', admin: 'Admin', logout: 'Log out',
        askPlaceholder: 'Ask about ocean temperature, salinity, floats...' },
  hi: { dashboard: 'डैशबोर्ड', chat: 'एआई चैट', explorer: 'एक्सप्लोरर', map: 'मानचित्र', reports: 'रिपोर्ट', admin: 'व्यवस्थापक', logout: 'लॉग आउट',
        askPlaceholder: 'समुद्री तापमान, लवणता या फ्लोट के बारे में पूछें...' },
  ta: { dashboard: 'டாஷ்போர்டு', chat: 'AI அரட்டை', explorer: 'ஆய்வு', map: 'வரைபடம்', reports: 'அறிக்கைகள்', admin: 'நிர்வாகி', logout: 'வெளியேறு',
        askPlaceholder: 'கடல் வெப்பநிலை, உப்புத்தன்மை, மிதவைகள் பற்றிக் கேளுங்கள்...' },
}

const LanguageContext = createContext<LanguageContextValue | undefined>(undefined)

export function LanguageProvider({ children }: { children: React.ReactNode }) {
  const [language, setState] = useState<Language>(() => {
    const saved = localStorage.getItem(STORAGE_KEY)
    return saved === 'hi' || saved === 'ta' ? saved : 'en'
  })
  const setLanguage = useCallback((l: Language) => { localStorage.setItem(STORAGE_KEY, l); setState(l) }, [])
  return <LanguageContext.Provider value={{ language, setLanguage, labels: DICTIONARY[language] }}>{children}</LanguageContext.Provider>
}

export function useLanguage() {
  const ctx = useContext(LanguageContext)
  if (!ctx) throw new Error('useLanguage must be used within LanguageProvider')
  return ctx
}
