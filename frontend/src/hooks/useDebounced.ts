import { useEffect, useState } from 'react'

/** Returns `value` after it has stopped changing for `delayMs` (avoids a request per keystroke). */
export function useDebounced<T>(value: T, delayMs = 350): T {
  const [v, setV] = useState(value)
  useEffect(() => {
    const id = setTimeout(() => setV(value), delayMs)
    return () => clearTimeout(id)
  }, [value, delayMs])
  return v
}
