import { CheckCheck } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { useMarkAllNotificationsRead } from '@/hooks/useNotifications'

export function MarkAllReadButton({ disabled }: { disabled: boolean }) {
  const markAll = useMarkAllNotificationsRead()
  return (
    <Button variant="ghost" size="sm" disabled={disabled || markAll.isPending} onClick={() => markAll.mutate()}>
      <CheckCheck /> Mark all as read
    </Button>
  )
}
