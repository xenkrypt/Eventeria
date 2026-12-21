import { useEffect, useRef, useState } from 'react'

export function useExitTransition(duration = 480) {
  const [leaving, setLeaving] = useState(false)
  const timer = useRef<number | undefined>(undefined)

  useEffect(() => () => window.clearTimeout(timer.current), [])

  const leave = (then: () => void) => {
    setLeaving(true)
    timer.current = window.setTimeout(then, duration)
  }

  return { leaving, leave }
}
