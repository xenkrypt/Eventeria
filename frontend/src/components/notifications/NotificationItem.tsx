import { useNavigate } from 'react-router'
import { useMarkNotificationRead } from '@/hooks/useNotifications'
import { formatDateTime } from '@/lib/format'
import { cn } from '@/lib/utils'
import type { NotificationDto } from '@/types/notifications'

interface NotificationItemProps {
  notification: NotificationDto
  onOpen?: () => void
}

export function NotificationItem({ notification, onOpen }: NotificationItemProps) {
  const navigate = useNavigate()
  const markRead = useMarkNotificationRead()

  const open = () => {
    if (!notification.read) markRead.mutate(notification.id)
    onOpen?.()
    if (notification.bookingId) void navigate(`/tickets/${notification.bookingId}`)
  }

  return (
    <button
      type="button"
      onClick={open}
      className={cn(
        'flex w-full items-start gap-3 px-4 py-3 text-left transition-colors hover:bg-muted',
        !notification.read && 'bg-violet-50 dark:bg-violet-950/30',
      )}
    >
      <span
        aria-hidden="true"
        className={cn('mt-1.5 size-2 shrink-0 rounded-full', notification.read ? 'bg-transparent' : 'bg-violet-600')}
      />
      <span className="min-w-0 flex-1 space-y-0.5">
        <span className={cn('block text-sm', !notification.read && 'font-semibold')}>
          {notification.message}
          {!notification.read && <span className="sr-only"> (unread)</span>}
        </span>
        <span className="block text-xs text-muted-foreground">{formatDateTime(notification.createdAt)}</span>
      </span>
    </button>
  )
}
