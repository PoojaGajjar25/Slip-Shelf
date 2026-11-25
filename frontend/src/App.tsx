import { useEffect, useState } from 'react'
import { PurchaseDialog } from './PurchaseDialog'
import { daysUntil, formatDate, loadInbox, localToday } from './purchases'
import type { Deadline } from './purchases'

type View = 'upcoming' | 'purchases'
type Inbox = Awaited<ReturnType<typeof loadInbox>>
type DeadlineFilter = { kind: Deadline['kind'] | ''; from: string; to: string }

const emptyFilter: DeadlineFilter = { kind: '', from: '', to: '' }

function matchesDeadline(kind: Deadline['kind'], date: string | null, filter: DeadlineFilter) {
  return date !== null &&
    (!filter.kind || kind === filter.kind) &&
    (!filter.from || date >= filter.from) &&
    (!filter.to || date <= filter.to)
}

export function App() {
  const [view, setView] = useState<View>('upcoming')
  const [inbox, setInbox] = useState<Inbox | null>(null)
  const [selected, setSelected] = useState<number | null | undefined>(undefined)
  const [query, setQuery] = useState('')
  const [deadlineFilter, setDeadlineFilter] = useState(emptyFilter)
  const [error, setError] = useState(false)
  const [revision, setRevision] = useState(0)
  const [message, setMessage] = useState('')
  const today = localToday()
  const upcoming = view === 'upcoming'

  useEffect(() => {
    const controller = new AbortController()
    loadInbox(today, controller.signal).then(data => {
      if (!controller.signal.aborted) setInbox(data)
    }).catch(() => {
      if (!controller.signal.aborted) setError(true)
    })
    return () => controller.abort()
  }, [revision, today])

  function refresh() {
    setInbox(null)
    setError(false)
    setRevision(version => version + 1)
  }

  function openPurchase(id: number | null) {
    setMessage('')
    setSelected(id)
  }

  function afterWrite(notice: string) {
    setSelected(undefined)
    setMessage(notice)
    refresh()
  }

  const search = query.trim().toLocaleLowerCase()
  const { from, to, kind } = deadlineFilter
  const filteringByDeadline = Boolean(from || to || kind)
  const invalidRange = Boolean(from && to && from > to)
  const allPurchases = inbox?.purchases ?? []
  const merchantById = new Map(allPurchases.map(purchase => [purchase.id, purchase.merchant]))
  const filtersApplied = Boolean(search || filteringByDeadline)

  function matchesSearch(itemName: string, merchant = '') {
    return itemName.toLocaleLowerCase().includes(search) || merchant.toLocaleLowerCase().includes(search)
  }

  const purchases = allPurchases.filter(purchase =>
    matchesSearch(purchase.itemName, purchase.merchant) &&
    (!filteringByDeadline ||
      matchesDeadline('RETURN', purchase.returnBy, deadlineFilter) ||
      matchesDeadline('WARRANTY', purchase.warrantyUntil, deadlineFilter)),
  )
  const deadlines = inbox?.deadlines.filter(deadline =>
    matchesSearch(deadline.itemName, merchantById.get(deadline.purchaseId)) &&
    matchesDeadline(deadline.kind, deadline.dueOn, deadlineFilter),
  ) ?? []

  return (
    <div className="layout">
      <aside className="sidebar">
        <div className="brand">
          <span className="brand-icon" aria-hidden="true"><span /></span>
          <span>Return &amp; Warranty<small>Inbox</small></span>
        </div>
        <nav className="navigation" aria-label="Inbox views">
          <button type="button" aria-current={upcoming ? 'page' : undefined} onClick={() => setView('upcoming')}>
            <span className="nav-icon calendar" aria-hidden="true" /> Upcoming
          </button>
          <button type="button" aria-current={!upcoming ? 'page' : undefined} onClick={() => setView('purchases')}>
            <span className="nav-icon records-icon" aria-hidden="true" /> All purchases
          </button>
        </nav>
      </aside>
      <main className="workspace">
        <header className="page-header">
          <div>
            <time className="page-date" dateTime={today}>{formatDate(today)}</time>
            <h1>{upcoming ? 'Upcoming deadlines' : 'All purchases'}</h1>
            <p>{upcoming ? 'Keep track of return windows and warranty expiry dates.' : 'Find your purchases and update their details.'}</p>
          </div>
          <button className="button primary" type="button" onClick={() => openPurchase(null)}>
            <span className="plus" aria-hidden="true">+</span> Add purchase
          </button>
        </header>
        <div role="status" className={message ? 'status' : 'visually-hidden'}>{message}</div>
        {inbox && !error && (
          <DeadlineFilters query={query} filter={deadlineFilter} invalidRange={invalidRange}
            onSearch={setQuery} onChange={setDeadlineFilter} onReset={() => {
              setQuery('')
              setDeadlineFilter(emptyFilter)
            }} />
        )}
        {error ? (
          <div className="empty">
            <p role="alert">Couldn’t load your inbox. Check that the Spring Boot API is running.</p>
            <button className="button secondary" type="button" onClick={refresh}>Try again</button>
          </div>
        ) : inbox === null ? (
          <p className="empty" role="status">Loading your inbox…</p>
        ) : invalidRange ? null : upcoming ? (
          <UpcomingDeadlines deadlines={deadlines} merchantById={merchantById} today={today} filtered={filtersApplied}
            onOpen={openPurchase} />
        ) : (
          <>
            <p className="purchase-count">{purchases.length} {purchases.length === 1 ? 'purchase' : 'purchases'}</p>
            {purchases.length ? (
              <div className="data-panel">
                <div className="table-header purchase-row" aria-hidden="true">
                  <span>Item</span><span>Purchase date</span><span>Status</span>
                </div>
                <ul aria-label="Purchases">
                  {purchases.map(purchase => (
                    <li key={purchase.id}>
                      <button className="record purchase-row" type="button" onClick={() => openPurchase(purchase.id)}>
                        <span className="record-name"><strong>{purchase.itemName}</strong><small>{purchase.merchant}</small></span>
                        <time dateTime={purchase.purchasedOn}>{formatDate(purchase.purchasedOn)}</time>
                        <span className={purchase.returned ? 'chip returned' : 'chip tracking'}>
                          {purchase.returned ? 'Returned' : 'Tracking'}
                        </span>
                      </button>
                    </li>
                  ))}
                </ul>
              </div>
            ) : (
              <div className="empty">
                <h2>{filtersApplied ? 'No matching purchases' : 'No purchases yet'}</h2>
                <p>{filtersApplied ? 'Try changing your search or date range.' : 'Add a purchase to save its return or warranty date.'}</p>
              </div>
            )}
          </>
        )}
      </main>
      {selected !== undefined && (
        <PurchaseDialog id={selected} onClose={() => setSelected(undefined)} onWritten={afterWrite} />
      )}
    </div>
  )
}

type DeadlineFiltersProps = {
  query: string
  filter: DeadlineFilter
  invalidRange: boolean
  onSearch: (query: string) => void
  onChange: (filter: DeadlineFilter) => void
  onReset: () => void
}

function DeadlineFilters({ query, filter, invalidRange, onSearch, onChange, onReset }: DeadlineFiltersProps) {
  return (
    <fieldset className="filters">
      <legend>Filters</legend>
      <div className="filter-fields">
        <label className="filter-search">Item or merchant
          <input type="search" value={query} placeholder="Search purchases"
            onChange={event => onSearch(event.target.value)} />
        </label>
        <label>Deadline type
          <select value={filter.kind} onChange={event => {
            const value = event.target.value
            const kind = value === 'RETURN' || value === 'WARRANTY' ? value : ''
            onChange({ ...filter, kind })
          }}>
            <option value="">Return or warranty</option>
            <option value="RETURN">Return</option>
            <option value="WARRANTY">Warranty</option>
          </select>
        </label>
        <label>From
          <input type="date" value={filter.from}
            onChange={event => onChange({ ...filter, from: event.target.value })} />
        </label>
        <label>To
          <input type="date" value={filter.to} aria-invalid={invalidRange || undefined}
            aria-describedby={invalidRange ? 'date-range-error' : undefined}
            onChange={event => onChange({ ...filter, to: event.target.value })} />
        </label>
        <button type="button" className="button secondary" disabled={!query && !filter.from && !filter.to && !filter.kind}
          onClick={onReset}>Clear filters</button>
      </div>
      {invalidRange && <p id="date-range-error" role="alert">The To date must be on or after the From date.</p>}
    </fieldset>
  )
}

type UpcomingProps = {
  deadlines: Deadline[]
  merchantById: ReadonlyMap<number, string>
  today: string
  filtered: boolean
  onOpen: (id: number) => void
}

function UpcomingDeadlines({ deadlines, merchantById, today, filtered, onOpen }: UpcomingProps) {
  const dueSoon = deadlines.filter(deadline => daysUntil(deadline.dueOn, today) <= 7).length
  const returnCount = deadlines.filter(deadline => deadline.kind === 'RETURN').length

  return (
    <>
      <dl className="summary">
        <div className="summary-soon"><dt>Due within 7 days</dt><dd>{dueSoon}</dd></div>
        <div className="summary-return"><dt>Return deadlines</dt><dd>{returnCount}</dd></div>
        <div className="summary-warranty"><dt>Warranty expiries</dt><dd>{deadlines.length - returnCount}</dd></div>
      </dl>
      {deadlines.length ? (
        <div className="data-panel">
          <div className="table-header deadline-row" aria-hidden="true">
            <span>Item</span><span>Deadline</span><span>Due date</span><span>Time left</span>
          </div>
          <ul aria-label="Upcoming deadlines">
            {deadlines.map(deadline => {
              const days = daysUntil(deadline.dueOn, today)
              const isReturn = deadline.kind === 'RETURN'
              return (
                <li key={deadline.purchaseId + '-' + deadline.kind}>
                  <button className="record deadline-row" type="button" onClick={() => onOpen(deadline.purchaseId)}>
                    <span className="record-name">
                      <strong>{deadline.itemName}</strong>
                      <small>{merchantById.get(deadline.purchaseId)}</small>
                    </span>
                    <span className={isReturn ? 'chip return' : 'chip warranty'}>{isReturn ? 'Return' : 'Warranty'}</span>
                    <time dateTime={deadline.dueOn}>{formatDate(deadline.dueOn)}</time>
                    <span className={days <= 7 ? 'due urgent' : 'due'}>
                      {days === 0 ? 'Today' : days === 1 ? '1 day' : days + ' days'}
                    </span>
                  </button>
                </li>
              )
            })}
          </ul>
        </div>
      ) : (
        <div className="empty">
          <h2>{filtered ? 'No matching deadlines' : 'No upcoming deadlines'}</h2>
          <p>{filtered ? 'Try changing your search, deadline type, or date range.' : 'Future return and warranty dates will appear here.'}</p>
        </div>
      )}
    </>
  )
}
