import { request } from '@/api/client'
import type { Page } from '@/types/api'
import type { NotificationDto, NotificationQuery, UnreadCountDto } from '@/types/notifications'

export const listNotifications = ({ unreadOnly, page, size }: NotificationQuery) =>
  request<Page<NotificationDto>>('/api/notifications', { query: { unreadOnly: String(unreadOnly), page: page - 1, size } })

export const getUnreadCount = () => request<UnreadCountDto>('/api/notifications/unread-count')

export const markNotificationRead = (id: string) =>
  request<NotificationDto>(`/api/notifications/${id}/read`, { method: 'POST' })

export const markAllNotificationsRead = () => request<void>('/api/notifications/read-all', { method: 'POST' })
