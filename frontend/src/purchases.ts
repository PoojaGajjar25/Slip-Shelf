export type PurchaseInput = {
  itemName: string
  merchant: string
  merchantContactNo: string | null
  purchasedOn: string
  returnBy: string | null
  warrantyUntil: string | null
  returned: boolean
}

export type Purchase = PurchaseInput & { id: number }

export type Deadline = {
  purchaseId: number
  itemName: string
  kind: 'RETURN' | 'WARRANTY'
  dueOn: string
}

async function send(path: string, options?: RequestInit) {
  const response = await fetch(path, options)
  if (!response.ok) {
    const problem = await response.json().catch(() => null)
    const detail = typeof problem?.detail === 'string' ? problem.detail : 'The API request failed. Please try again.'
    throw new Error(detail)
  }
  return response
}

async function read<T>(path: string, options?: RequestInit): Promise<T> {
  return (await send(path, options)).json()
}

export async function loadInbox(today: string, signal: AbortSignal) {
  const [purchases, deadlines] = await Promise.all([
    read<Purchase[]>('/api/purchases', { signal }),
    read<Deadline[]>('/api/deadlines/upcoming?' + new URLSearchParams({ from: today }), { signal }),
  ])
  return { purchases, deadlines }
}

export function loadPurchase(id: number, signal: AbortSignal) {
  return read<Purchase>('/api/purchases/' + id, { signal })
}

export async function savePurchase(input: PurchaseInput, id?: number) {
  const creating = id === undefined
  await send(creating ? '/api/purchases' : '/api/purchases/' + id, {
    method: creating ? 'POST' : 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(input),
  })
}

export async function deletePurchase(id: number) {
  await send('/api/purchases/' + id, { method: 'DELETE' })
}

export function localToday() {
  const now = new Date()
  const month = String(now.getMonth() + 1).padStart(2, '0')
  const day = String(now.getDate()).padStart(2, '0')
  return [now.getFullYear(), month, day].join('-')
}

const calendarFormat = new Intl.DateTimeFormat(undefined, {
  day: 'numeric', month: 'short', year: 'numeric', timeZone: 'UTC',
})

function calendarDay(date: string) {
  return new Date(date + 'T00:00:00Z')
}

export function formatDate(date: string) {
  return calendarFormat.format(calendarDay(date))
}

export function daysUntil(date: string, today: string) {
  return (calendarDay(date).getTime() - calendarDay(today).getTime()) / 86_400_000
}
