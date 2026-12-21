import { useCallback, useMemo } from 'react'
import { useSearchParams } from 'react-router'
import type { EventFilters } from '@/types/events'

const FILTER_KEYS = ['q', 'category', 'location', 'from', 'to'] as const

export function useDiscoveryFilters() {
  const [params, setParams] = useSearchParams()

  const filters = useMemo<EventFilters>(() => {
    const page = Number(params.get('page'))
    return {
      q: params.get('q') ?? '',
      category: params.get('category') ?? '',
      location: params.get('location') ?? '',
      from: params.get('from') ?? '',
      to: params.get('to') ?? '',
      page: Number.isInteger(page) && page > 1 ? page : 1,
    }
  }, [params])

  const hasFilters = FILTER_KEYS.some((key) => filters[key] !== '')

  const setFilters = useCallback(
    (patch: Partial<Omit<EventFilters, 'page'>>) => {
      setParams(
        (previous) => {
          const next = new URLSearchParams(previous)
          Object.entries(patch).forEach(([key, value]) => {
            if (value) next.set(key, value)
            else next.delete(key)
          })
          next.delete('page')
          return next
        },
        { replace: true },
      )
    },
    [setParams],
  )

  const setPage = useCallback(
    (page: number) => {
      setParams((previous) => {
        const next = new URLSearchParams(previous)
        if (page > 1) next.set('page', String(page))
        else next.delete('page')
        return next
      })
      window.scrollTo({ top: 0, behavior: 'smooth' })
    },
    [setParams],
  )

  const clearFilters = useCallback(() => setParams({}, { replace: true }), [setParams])

  return { filters, hasFilters, setFilters, setPage, clearFilters }
}
