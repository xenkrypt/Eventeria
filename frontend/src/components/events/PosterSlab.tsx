import { useRef, type PointerEvent, type ReactNode } from 'react'
import { cn } from '@/lib/utils'

const THICKNESS_LAYERS = 14
const MAX_TILT = 20

export function PosterSlab({ className, children }: { className?: string; children: ReactNode }) {
  const slab = useRef<HTMLDivElement>(null)

  const track = (event: PointerEvent<HTMLDivElement>) => {
    const node = slab.current
    if (!node || event.pointerType !== 'mouse') return
    const box = node.getBoundingClientRect()
    const x = (event.clientX - box.left) / box.width
    const y = (event.clientY - box.top) / box.height
    node.style.setProperty('--ry', `${((x - 0.5) * 2 * MAX_TILT).toFixed(2)}deg`)
    node.style.setProperty('--rx', `${((0.5 - y) * 2 * MAX_TILT).toFixed(2)}deg`)
    node.style.setProperty('--gx', `${(x * 100).toFixed(1)}%`)
    node.style.setProperty('--gy', `${(y * 100).toFixed(1)}%`)
  }

  const reset = () => {
    const node = slab.current
    if (!node) return
    for (const name of ['--rx', '--ry']) node.style.removeProperty(name)
  }

  return (
    <div className="[perspective:2200px]" onPointerMove={track} onPointerLeave={reset}>
      <div
        ref={slab}
        className={cn(
          'group/slab relative transition-transform duration-500 ease-[cubic-bezier(0.22,1,0.36,1)] [transform-style:preserve-3d]',
          'group-hover/card:[transform:translateY(-10px)_translateZ(40px)_rotateX(var(--rx,10deg))_rotateY(var(--ry,-18deg))]',
          className,
        )}
      >
        {Array.from({ length: THICKNESS_LAYERS }, (_, index) => (
          <span
            key={index}
            aria-hidden="true"
            className="pointer-events-none absolute inset-0 rounded-[inherit] bg-[color-mix(in_oklch,var(--card),var(--foreground)_60%)] transition-opacity duration-300 group-hover/card:opacity-100"
            style={{
              transform: `translateZ(${-(index + 1) * 2}px)`,
              filter: `brightness(${1 - (index / THICKNESS_LAYERS) * 0.5})`,
            }}
          />
        ))}
        <span
          aria-hidden="true"
          className="pointer-events-none absolute inset-x-3 -bottom-2 top-6 rounded-[inherit] bg-black/40 opacity-0 blur-xl transition-opacity duration-500 [transform:translateZ(-30px)] group-hover/card:opacity-70"
        />
        <div className="relative overflow-hidden rounded-[inherit] ring-1 ring-white/20 [backface-visibility:hidden]">
          {children}
          <span
            aria-hidden="true"
            className="pointer-events-none absolute inset-0 opacity-0 mix-blend-soft-light transition-opacity duration-300 group-hover/card:opacity-100"
            style={{ background: 'radial-gradient(circle at var(--gx,30%) var(--gy,20%), rgb(255 255 255 / 0.7), transparent 55%)' }}
          />
        </div>
      </div>
    </div>
  )
}
