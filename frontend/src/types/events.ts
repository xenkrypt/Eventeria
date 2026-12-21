export type EventStatus = 'DRAFT' | 'PUBLISHED' | 'CANCELLED'

export interface EventDto {
  id: string
  organizerId: string
  title: string
  description: string | null
  category: string
  location: string
  startsAt: string
  posterUrl: string | null
  priceCents: number
  capacity: number
  availableTickets: number | null
  status: EventStatus
  createdAt: string
  updatedAt: string
}

export interface EventInput {
  title: string
  description: string
  category: string
  location: string
  startsAt: string
  posterUrl: string
  priceCents: number
  capacity: number
}

export interface EventFilters {
  q: string
  category: string
  location: string
  from: string
  to: string
  page: number
}

export interface PosterUploadResponse {
  url: string
}
