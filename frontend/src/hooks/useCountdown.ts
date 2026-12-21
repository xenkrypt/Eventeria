import { useEffect, useState } from 'react'

export function useCountdown(expiresAt: string): number {
  const target = new Date(expiresAt).getTime()
  const [remaining, setRemaining] = useState(() => Math.max(0, target - Date.now()))

  useEffect(() => {
    const timer = window.setInterval(() => {
      const left = Math.max(0, target - Date.now())
      setRemaining(left)
      if (left === 0) window.clearInterval(timer)
    }, 1000)
    return () => window.clearInterval(timer)
  }, [target])

  return remaining
}
