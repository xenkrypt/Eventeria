import { Link } from 'react-router'
import { MarkAllReadButton } from '@/components/notifications/MarkAllReadButton'
import { NotificationItem } from '@/components/notifications/NotificationItem'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { useNotifications, useUnreadCount } from '@/hooks/useNotifications'

const PANEL_SIZE = 5

function PanelBody({ onClose }: { onClose: () => void }) {
  const notifications = useNotifications({ unreadOnly: false, page: 1, size: PANEL_SIZE })

  if (notifications.isPending) {
    return (
      <div className="space-y-3 p-4" aria-busy="true" aria-label="Loading notifications">
        <Skeleton className="h-4 w-3/4" />
        <Skeleton className="h-4 w-1/2" />
        <Skeleton className="h-4 w-2/3" />
      </div>
    )
  }
  if (notifications.isError) {
    return (
      <div role="alert" className="space-y-2 p-4 text-center text-sm">
        <p className="text-muted-foreground">Could not load notifications.</p>
        <Button variant="outline" size="sm" onClick={() => void notifications.refetch()}>
          Try again
        </Button>
      </div>
    )
  }
  if (notifications.data.content.length === 0) {
    return <p className="p-6 text-center text-sm text-muted-foreground">You have no notifications yet.</p>
  }
  return (
    <div className="divide-y">
      {notifications.data.content.map((notification) => (
        <NotificationItem key={notification.id} notification={notification} onOpen={onClose} />
      ))}
    </div>
  )
}

export function NotificationPanel({ onClose }: { onClose: () => void }) {
  const unread = useUnreadCount()

  return (
    <div>
      <div className="flex items-center justify-between border-b px-4 py-2">
        <h2 className="text-sm font-semibold">Notifications</h2>
        <MarkAllReadButton disabled={(unread.data?.count ?? 0) === 0} />
      </div>
      <PanelBody onClose={onClose} />
      <div className="border-t p-2 text-center">
        <Button variant="ghost" size="sm" asChild>
          <Link to="/notifications" onClick={onClose}>
            View all
          </Link>
        </Button>
      </div>
    </div>
  )
}
