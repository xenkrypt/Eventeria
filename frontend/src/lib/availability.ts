export const MAX_TICKETS_PER_RESERVATION = 6
export const LOW_STOCK_THRESHOLD = 5
export const AVAILABILITY_REFRESH_MS = 15_000

export type AvailabilityLevel = 'sold-out' | 'low' | 'available'

export const availabilityLevel = (available: number): AvailabilityLevel => {
  if (available <= 0) return 'sold-out'
  return available <= LOW_STOCK_THRESHOLD ? 'low' : 'available'
}
