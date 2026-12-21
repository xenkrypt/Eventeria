import { useState } from 'react'
import { Link } from 'react-router'
import { EmptyState } from '@/components/feedback/EmptyState'
import { ErrorState } from '@/components/feedback/ErrorState'
import { Pagination } from '@/components/events/Pagination'
import { MarkAllReadButton } from '@/components/notifications/MarkAllReadButton'
import { NotificationItem } from '@/components/notifications/NotificationItem'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'
import { Tabs, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { useNotifications, useUnreadCount } from '@/hooks/useNotifications'

const PAGE_SIZE = 10

type Filter = 'all' | 'unread'

function ListSkeleton() {
  return (
    <div className="space-y-4 rounded-2xl border p-4" aria-busy="true" aria-label="Loading notifications">
      {Array.from({ length: 4 }, (_, index) => (
        <Skeleton key={index} className="h-10 w-full" />
      ))}
    </div>
  )
}

export default function NotificationsPage() {
  const [filter, setFilter] = useState<Filter>('all')
  const [page, setPage] = useState(1)
  const notifications = useNotifications({ unreadOnly: filter === 'unread', page, size: PAGE_SIZE })
  const unread = useUnreadCount()

  const changeFilter = (value: string) => {
    setFilter(value === 'unread' ? 'unread' : 'all')
    setPage(1)
  }

  return (
    <div className="mx-auto max-w-2xl space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-bold tracking-tight">Notifications</h1>
        <MarkAllReadButton disabled={(unread.data?.count ?? 0) === 0} />
      </div>
      <Tabs value={filter} onValueChange={changeFilter}>
        <TabsList>
          <TabsTrigger value="all">All</TabsTrigger>
          <TabsTrigger value="unread">Unread</TabsTrigger>
        </TabsList>
      </Tabs>

      {notifications.isPending && <ListSkeleton />}
      {notifications.isError && (
        <ErrorState message={notifications.error.message} onRetry={() => void notifications.refetch()} />
      )}
      {notifications.data &&
        (notifications.data.content.length === 0 ? (
          <EmptyState
            title={filter === 'unread' ? 'You are all caught up' : 'No notifications yet'}
            description={
              filter === 'unread'
                ? 'There is nothing unread right now.'
                : 'Booking confirmations and cancellations will show up here.'
            }
            action={
              <Button asChild>
                <Link to="/bookings">My tickets</Link>
              </Button>
            }
          />
        ) : (
          <>
            <div className="divide-y overflow-hidden rounded-2xl border">
              {notifications.data.content.map((notification) => (
                <NotificationItem key={notification.id} notification={notification} />
              ))}
            </div>
            <Pagination page={page} totalPages={notifications.data.totalPages} onPageChange={setPage} />
          </>
        ))}
    </div>
  )
}
