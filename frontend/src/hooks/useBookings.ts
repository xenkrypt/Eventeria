import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { cancelBooking, getBooking, listBookings } from '@/api/bookings'
import { confirmReservation } from '@/api/reservations'
import { eventKeys } from '@/hooks/useEvents'
import { notificationKeys } from '@/hooks/useNotifications'
import type { BookingDto } from '@/types/bookings'

export const bookingKeys = {
  all: ['bookings'] as const,
  detail: (id: string) => ['bookings', id] as const,
}

export const useBookings = () => useQuery({ queryKey: bookingKeys.all, queryFn: listBookings })

export const useBooking = (id: string) =>
  useQuery({ queryKey: bookingKeys.detail(id), queryFn: () => getBooking(id), retry: false })

function useRefreshBookings() {
  const queryClient = useQueryClient()
  return (booking: BookingDto) => {
    queryClient.setQueryData(bookingKeys.detail(booking.id), booking)
    void queryClient.invalidateQueries({ queryKey: bookingKeys.all })
    void queryClient.invalidateQueries({ queryKey: eventKeys.publicEvents })
    void queryClient.invalidateQueries({ queryKey: notificationKeys.all })
  }
}

export function useConfirmReservation() {
  const refresh = useRefreshBookings()
  return useMutation({ mutationFn: (reservationId: string) => confirmReservation(reservationId), onSuccess: refresh })
}

export function useCancelBooking() {
  const refresh = useRefreshBookings()
  return useMutation({ mutationFn: (bookingId: string) => cancelBooking(bookingId), onSuccess: refresh })
}
