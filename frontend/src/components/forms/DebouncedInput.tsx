import { useEffect, useRef, useState, type ComponentProps } from 'react'
import { Input } from '@/components/ui/input'

interface DebouncedInputProps extends Omit<ComponentProps<typeof Input>, 'value' | 'onChange'> {
  value: string
  onCommit: (value: string) => void
  delay?: number
}

export function DebouncedInput({ value, onCommit, delay = 350, ...props }: DebouncedInputProps) {
  const [text, setText] = useState(value)
  const [syncedValue, setSyncedValue] = useState(value)
  const timer = useRef<number | undefined>(undefined)
  const latestOnCommit = useRef(onCommit)

  if (value !== syncedValue) {
    setSyncedValue(value)
    setText(value)
  }

  useEffect(() => {
    latestOnCommit.current = onCommit
  })

  useEffect(() => () => window.clearTimeout(timer.current), [])

  return (
    <Input
      {...props}
      value={text}
      onChange={(event) => {
        const next = event.target.value
        setText(next)
        window.clearTimeout(timer.current)
        timer.current = window.setTimeout(() => latestOnCommit.current(next), delay)
      }}
    />
  )
}
