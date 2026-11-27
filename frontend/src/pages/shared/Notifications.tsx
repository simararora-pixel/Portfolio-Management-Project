import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { api } from '../../api/client'
import { useApi } from '../../api/useApi'
import type { NotificationView, Page } from '../../api/types'
import { Badge, ErrorBox, Loading, PageHeader } from '../../components/ui'
import { dateTime } from '../../utils/format'

export default function Notifications() {
  const [page, setPage] = useState(0)
  const { data, loading, error, reload } = useApi<Page<NotificationView>>(`/api/notifications?page=${page}&size=20`)
  const navigate = useNavigate()
  const open = async (n: NotificationView) => {
    if (!n.read) await api.post(`/api/notifications/${n.id}/read`)
    if (n.link) navigate(n.link); else reload()
  }
  return (
    <div className="feature-page">
      <PageHeader eyebrow="INBOX" title="Notifications"
        actions={<button className="secondary-button" onClick={async () => { await api.post('/api/notifications/read-all'); reload() }}>Mark all as read</button>} />
      {loading ? <Loading /> : error ? <ErrorBox message={error} onRetry={reload} /> : (
        <section className="feature-card">
          {data!.items.length === 0 ? <div className="state-box muted">You're all caught up.</div> : (
            <ul className="notification-list">
              {data!.items.map((n) => (
                <li key={n.id} className={n.read ? '' : 'unread'}>
                  <button onClick={() => open(n)}>
                    <Badge value={n.category} />
                    <span className="wrap">{n.message}</span>
                    <small className="muted">{dateTime(n.createdAt)}</small>
                  </button>
                </li>
              ))}
            </ul>
          )}
          {data!.totalPages > 1 && (
            <div className="pager">
              <button className="text-button" disabled={page === 0} onClick={() => setPage(page - 1)}>← Newer</button>
              <span className="muted">Page {page + 1} of {data!.totalPages}</span>
              <button className="text-button" disabled={page >= data!.totalPages - 1} onClick={() => setPage(page + 1)}>Older →</button>
            </div>
          )}
        </section>
      )}
    </div>
  )
}
