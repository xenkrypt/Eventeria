import type { ReactNode } from 'react'
import symbol from '@/assets/eventeria-symbol.png'
import BlurText from '@/components/bits/BlurText'
import { cn } from '@/lib/utils'

interface AuthCardProps {
  title: string
  subtitle: string
  footer: ReactNode
  leaving?: boolean
  children: ReactNode
}

export function AuthCard({ title, subtitle, footer, leaving = false, children }: AuthCardProps) {
  return (
    <div
      className={cn(
        'glass stagger mx-auto w-full max-w-md space-y-6 rounded-3xl p-8 shadow-xl shadow-brand/5',
        leaving ? 'animate-leave' : 'animate-rise-in [--delay:120ms]',
      )}
    >
      <div className="space-y-2 text-center">
        <img src={symbol} alt="" className="animate-float-soft mx-auto h-16 w-auto drop-shadow-md" />
        <h1 className="text-4xl font-bold tracking-tight">
          <BlurText text={title} delay={90} animateBy="words" trigger="load" className="justify-center" />
        </h1>
        <p className="text-muted-foreground">{subtitle}</p>
      </div>
      {children}
      <p className="text-center text-muted-foreground">{footer}</p>
    </div>
  )
}
