import { useEffect, useRef, useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { History, Send } from 'lucide-react'
import { fetchChatHistory, fetchSuggestions, sendChatQuery } from '@/api/chatApi'
import { useLanguage } from '@/context/LanguageContext'
import { errorMessage } from '@/utils/dataUtils'
import { v4 as uuid } from '@/utils/uuid'
import type { ChatMessage } from '@/types'
import ChatBubble from '@/components/ChatBubble'
import VoiceSearchButton from '@/components/VoiceSearchButton'
import GlassCard from '@/components/GlassCard'

const WELCOME: ChatMessage = {
  id: 'welcome', role: 'assistant', timestamp: new Date().toISOString(),
  text: "Hi! I'm FloatChat. Ask about sea temperature, salinity, depth profiles or ARGO float activity — pick a suggestion or type your own question (English, हिन्दी or தமிழ்).",
}

export default function ChatPage() {
  const { language, labels } = useLanguage()
  const qc = useQueryClient()
  const [messages, setMessages] = useState<ChatMessage[]>([WELCOME])
  const [input, setInput] = useState('')
  const endRef = useRef<HTMLDivElement>(null)

  const suggestions = useQuery({ queryKey: ['chat-suggestions'], queryFn: fetchSuggestions, staleTime: 5 * 60_000 })
  const history = useQuery({ queryKey: ['chat-history'], queryFn: () => fetchChatHistory(12) })

  useEffect(() => { endRef.current?.scrollIntoView({ behavior: 'smooth' }) }, [messages])

  const ask = useMutation({
    mutationFn: (text: string) => sendChatQuery(text, language),
    onSuccess: (response) => {
      setMessages((m) => [...m, { id: uuid(), role: 'assistant', text: response.answerText, response, timestamp: new Date().toISOString() }])
      qc.invalidateQueries({ queryKey: ['chat-history'] })
    },
    onError: (err) => {
      setMessages((m) => [...m, { id: uuid(), role: 'assistant', timestamp: new Date().toISOString(),
        text: errorMessage(err, 'Sorry, I could not reach the AI insight service. Please try again in a moment.') }])
    },
  })

  function submit(text: string) {
    const q = text.trim()
    if (!q || ask.isPending) return
    setMessages((m) => [...m, { id: uuid(), role: 'user', text: q, timestamp: new Date().toISOString() }])
    setInput('')
    ask.mutate(q)
  }

  return (
    <div className="grid lg:grid-cols-[1fr_16rem] gap-6 h-[calc(100vh-10rem)] md:h-[calc(100vh-6.5rem)]">
      <div className="flex flex-col min-h-0">
        <div className="mb-3">
          <p className="label-eyebrow">FloatChat</p>
          <h1 className="text-2xl md:text-3xl font-display font-semibold mt-1">AI Chat</h1>
        </div>

        <div className="flex-1 overflow-y-auto flex flex-col gap-4 pr-1 pb-4" aria-live="polite">
          {messages.map((m) => <ChatBubble key={m.id} message={m} />)}
          {ask.isPending && (
            <div className="flex items-center gap-1.5 pl-11 text-foam-500" aria-label="FloatChat is thinking">
              {[0, 0.15, 0.3].map((d) => <span key={d} className="h-2 w-2 rounded-full bg-surge-400 animate-bounce" style={{ animationDelay: `${d}s` }} />)}
            </div>
          )}
          <div ref={endRef} />
        </div>

        {messages.length <= 2 && suggestions.data && (
          <div className="flex flex-wrap gap-2 mb-3">
            {suggestions.data.map((s) => (
              <button key={s} onClick={() => submit(s)} className="text-xs px-3 py-1.5 rounded-full border border-ink/15 text-foam-300 hover:bg-ink/10 hover:text-surge-400 transition-colors">{s}</button>
            ))}
          </div>
        )}

        <GlassCard padded={false}>
          <form onSubmit={(e: FormEvent) => { e.preventDefault(); submit(input) }} className="flex items-center gap-2 p-2">
            <VoiceSearchButton language={language} onResult={(t) => submit(t)} />
            <input value={input} onChange={(e) => setInput(e.target.value)} maxLength={500} placeholder={labels.askPlaceholder} aria-label="Ask FloatChat"
              className="flex-1 bg-transparent px-2 py-2 text-sm outline-none placeholder:text-foam-500" />
            <button type="submit" disabled={ask.isPending || !input.trim()} className="btn-primary !px-3 !py-2.5" aria-label="Send"><Send size={16} /></button>
          </form>
        </GlassCard>
      </div>

      <GlassCard className="hidden lg:flex flex-col min-h-0 overflow-y-auto">
        <h3 className="font-display font-semibold text-sm mb-3 flex items-center gap-2"><History size={15} className="text-surge-400" /> Your recent questions</h3>
        {history.data?.length === 0 && <p className="text-xs text-foam-500">Nothing yet.</p>}
        <ul className="flex flex-col gap-1">
          {history.data?.map((h) => (
            <li key={h.id}><button onClick={() => submit(h.queryText)} className="w-full text-left text-xs px-2 py-1.5 rounded-lg hover:bg-ink/10 text-foam-300 line-clamp-2">{h.queryText}</button></li>
          ))}
        </ul>
      </GlassCard>
    </div>
  )
}
