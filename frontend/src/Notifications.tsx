import { useEffect, useState } from 'react'
import type { ApiRequest } from './api'
import { formatDate } from './purchases'
import type { Deadline } from './purchases'

type Notification = {
  id: number
  purchaseId: number
  itemName: string
  kind: Deadline['kind']
  deadlineOn: string
}

type Props = {
  request: ApiRequest
  onOpen: (id: number) => void
  revision: number
}

export function Notifications({ request, onOpen, revision }: Props) {
  const [notifications, setNotifications] = useState<Notification[] | null>(null)
  const [failed, setFailed] = useState(false)
  const [retry, setRetry] = useState(0)

  useEffect(() => {
    const controller = new AbortController()
    let timer: number | undefined

    async function refresh() {
      try {
        const response = await request('/api/notifications', { signal: controller.signal })
        const entries: Notification[] = await response.json()
        if (!controller.signal.aborted) {
          setNotifications(entries)
          setFailed(false)
        }
      } catch {
        if (!controller.signal.aborted) setFailed(true)
      } finally {
        if (!controller.signal.aborted) timer = window.setTimeout(refresh, 60_000)
      }
    }

    void refresh()
    return () => {
      controller.abort()
      window.clearTimeout(timer)
    }
  }, [request, revision, retry])

  if (failed) {
    return (
      <div className="empty" role="alert">
        <p>Couldn’t load notifications.</p>
        <button className="button secondary" type="button" onClick={() => setRetry(count => count + 1)}>Try again</button>
      </div>
    )
  }
  if (notifications === null) return <p className="empty" role="status">Loading notifications…</p>
  if (notifications.length === 0) {
    return (
      <div className="empty">
        <h2>No notifications yet</h2>
        <p>Return and warranty reminders will appear here when they’re due.</p>
      </div>
    )
  }

  return (
    <div className="data-panel">
      <div className="table-header purchase-row" aria-hidden="true">
        <span>Item</span><span>Deadline</span><span>Due date</span>
      </div>
      <ul aria-label="Deadline notifications">
        {notifications.map(notification => {
          const isReturn = notification.kind === 'RETURN'
          return (
            <li key={notification.id}>
              <button className="record purchase-row" type="button" onClick={() => onOpen(notification.purchaseId)}>
                <span className="record-name"><strong>{notification.itemName}</strong></span>
                <span className={isReturn ? 'chip return' : 'chip warranty'}>{isReturn ? 'Return' : 'Warranty'}</span>
                <time dateTime={notification.deadlineOn}>{formatDate(notification.deadlineOn)}</time>
              </button>
            </li>
          )
        })}
      </ul>
    </div>
  )
}
