import { useEffect, useRef, useState } from 'react'
import { Mic, MicOff } from 'lucide-react'
import clsx from 'clsx'

interface Props {
  onResult: (transcript: string) => void
  language: string
}

const LANG_MAP: Record<string, string> = { en: 'en-IN', hi: 'hi-IN', ta: 'ta-IN' }

/**
 * "Voice search" innovation feature. Uses the browser's built-in
 * SpeechRecognition API (Web Speech API) directly - no audio is sent to any
 * server, keeping this both privacy-friendly and dependency-free. Falls back
 * to a disabled state with a tooltip on browsers without support (e.g. Firefox).
 */
export default function VoiceSearchButton({ onResult, language }: Props) {
  const [listening, setListening] = useState(false)
  const [supported, setSupported] = useState(true)
  const recognitionRef = useRef<any>(null)
  // The recognizer is created once; always call the LATEST callback (avoids stale closures).
  const onResultRef = useRef(onResult)
  useEffect(() => { onResultRef.current = onResult }, [onResult])

  useEffect(() => {
    const SpeechRecognition = (window as any).SpeechRecognition || (window as any).webkitSpeechRecognition
    if (!SpeechRecognition) {
      setSupported(false)
      return
    }
    const recognition = new SpeechRecognition()
    recognition.continuous = false
    recognition.interimResults = false
    recognition.onresult = (event: any) => {
      const transcript = event.results[0][0].transcript
      onResultRef.current(transcript)
      setListening(false)
    }
    recognition.onerror = () => setListening(false)
    recognition.onend = () => setListening(false)
    recognitionRef.current = recognition
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  useEffect(() => {
    if (recognitionRef.current) {
      recognitionRef.current.lang = LANG_MAP[language] || 'en-IN'
    }
  }, [language])

  function toggleListening() {
    if (!supported || !recognitionRef.current) return
    if (listening) {
      recognitionRef.current.stop()
      setListening(false)
    } else {
      recognitionRef.current.start()
      setListening(true)
    }
  }

  return (
    <button
      type="button"
      onClick={toggleListening}
      disabled={!supported}
      title={supported ? 'Voice search' : 'Voice search is not supported in this browser'}
      className={clsx(
        'rounded-xl p-2.5 transition-all',
        listening ? 'bg-coral-500/20 text-coral-400 animate-pulse-slow' : 'btn-ghost',
        !supported && 'opacity-40 cursor-not-allowed'
      )}
    >
      {listening ? <MicOff size={18} /> : <Mic size={18} />}
    </button>
  )
}
