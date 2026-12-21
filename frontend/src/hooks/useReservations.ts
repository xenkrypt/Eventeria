import { useRef } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { isTransientError } from '@/api/client'
import { getReservation, releaseReservation, reserveTickets } from '@/api/reservations'
import { eventKeys } from '@/hooks/useEvents'

export const reservationKey = (id: string) => ['reservations', id] as const

interface Attempt {
  quantity: number
  key: string
}

export const useReservation = (id: string) =>
  useQuery({ queryKey: reservationKey(id), queryFn: () => getReservation(id), retry: false })

export function useReserveTickets(eventId: string) {
  const queryClient = useQueryClient()
  const attempt = useRef<Attempt | null>(null)

  return useMutation({
    mutationFn: (quantity: number) => {
      if (attempt.current?.quantity !== quantity) {
        attempt.current = { quantity, key: crypto.randomUUID() }
      }
      return reserveTickets(eventId, quantity, attempt.current.key)
    },
    onSuccess: (reservation) => {
      attempt.current = null
      queryClient.setQueryData(reservationKey(reservation.id), reservation)
    },
    onError: (error) => {
      if (!isTransientError(error)) attempt.current = null
    },
    onSettled: () => queryClient.invalidateQueries({ queryKey: eventKeys.publicEvents }),
  })
}

export function useReleaseReservation() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: string) => releaseReservation(id),
    onSuccess: (_, id) => {
      void queryClient.invalidateQueries({ queryKey: reservationKey(id) })
      void queryClient.invalidateQueries({ queryKey: eventKeys.publicEvents })
    },
  })
}
