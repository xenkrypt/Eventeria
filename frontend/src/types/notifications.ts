export type NotificationType = 'BOOKING_CONFIRMED' | 'BOOKING_CANCELLED'

export interface NotificationDto {
  id: string
  type: NotificationType
  message: string
  read: boolean
  createdAt: string
  bookingId: string | null
}

export interface UnreadCountDto {
  count: number
}

export interface NotificationQuery {
  unreadOnly: boolean
  page: number
  size: number
}
