import { useId, type MouseEvent } from 'react'
import { useTheme } from '@/theme/useTheme'
import { cn } from '@/lib/utils'

const RAYS = [0, 45, 90, 135, 180, 225, 270, 315]

export function ThemeToggle({ className }: { className?: string }) {
  const { theme, toggleTheme } = useTheme()
  const dark = theme === 'dark'
  const maskId = useId()

  const onClick = (event: MouseEvent<HTMLButtonElement>) => {
    const box = event.currentTarget.getBoundingClientRect()
    toggleTheme({ x: box.left + box.width / 2, y: box.top + box.height / 2 })
  }

  return (
    <button
      type="button"
      role="switch"
      aria-checked={dark}
      aria-label="Dark mode"
      onClick={onClick}
      className={cn(
        'group relative flex size-9 items-center justify-center rounded-full text-foreground outline-none transition-colors hover:bg-foreground/10 focus-visible:ring-3 focus-visible:ring-ring/50',
        className,
      )}
    >
      <svg
        viewBox="0 0 24 24"
        className="size-[22px] transition-transform duration-700 ease-[cubic-bezier(0.22,1,0.36,1)] group-hover:rotate-12 group-active:scale-90"
        style={{ transform: dark ? 'rotate(40deg)' : 'rotate(90deg)' }}
        fill="none"
        aria-hidden="true"
      >
        <mask id={maskId}>
          <rect width="24" height="24" fill="white" />
          <circle
            r="6.5"
            fill="black"
            className="transition-all duration-700 ease-[cubic-bezier(0.22,1,0.36,1)]"
            style={{ cx: dark ? 17 : 30, cy: dark ? 6.5 : 0 }}
          />
        </mask>
        <circle
          cx="12"
          cy="12"
          fill="currentColor"
          mask={`url(#${maskId})`}
          className="transition-all duration-700 ease-[cubic-bezier(0.22,1,0.36,1)]"
          style={{ r: dark ? 9 : 5 }}
        />
        <g
          stroke="currentColor"
          strokeWidth="1.8"
          strokeLinecap="round"
          className="origin-center transition-all duration-700 ease-[cubic-bezier(0.22,1,0.36,1)]"
          style={{ opacity: dark ? 0 : 1, transform: dark ? 'scale(0.4)' : 'scale(1)', transformOrigin: '12px 12px' }}
        >
          {RAYS.map((angle) => (
            <line key={angle} x1="12" y1="2.2" x2="12" y2="4.4" transform={`rotate(${angle} 12 12)`} />
          ))}
        </g>
      </svg>
    </button>
  )
}
