import { cn } from '@/lib/utils'

const GRADIENTS: Record<string, string> = {
  MUSIC: 'from-fuchsia-500 to-purple-700',
  TECH: 'from-sky-500 to-indigo-700',
  COLLEGE_FEST: 'from-orange-400 to-rose-600',
  WORKSHOP: 'from-emerald-500 to-teal-700',
  CONFERENCE: 'from-slate-500 to-slate-800',
  SPORTS: 'from-lime-500 to-green-700',
  OTHER: 'from-violet-500 to-indigo-600',
}

interface EventPosterProps {
  posterUrl: string | null
  category: string
  title: string
  className?: string
}

export function EventPoster({ posterUrl, category, title, className }: EventPosterProps) {
  if (posterUrl) {
    return <img src={posterUrl} alt={`Poster for ${title}`} loading="lazy" className={cn('object-cover', className)} />
  }
  return (
    <div
      aria-hidden="true"
      className={cn(
        'flex items-center justify-center bg-gradient-to-br text-4xl font-bold text-white/80',
        GRADIENTS[category] ?? GRADIENTS.OTHER,
        className,
      )}
    >
      {title.charAt(0).toUpperCase()}
    </div>
  )
}
