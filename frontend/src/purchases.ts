import type { ApiRequest } from './api'

export type PurchaseInput = {
  itemName: string
  merchant: string
  merchantContactNo: string | null
  purchasedOn: string
  returnBy: string | null
  warrantyUntil: string | null
  returned: boolean
}

export type ReceiptMetadata = {
  fileName: string
  contentType: string
  sizeBytes: number
  uploadedAt: string
}

export type Purchase = PurchaseInput & { id: number; receipt?: ReceiptMetadata }

export type Deadline = {
  purchaseId: number
  itemName: string
  kind: 'RETURN' | 'WARRANTY'
  dueOn: string
}

async function read<T>(request: ApiRequest, path: string, options?: RequestInit): Promise<T> {
  return (await request(path, options)).json()
}

export async function loadInbox(request: ApiRequest, today: string, signal: AbortSignal) {
  const [purchases, deadlines] = await Promise.all([
    read<Purchase[]>(request, '/api/purchases', { signal }),
    read<Deadline[]>(request, '/api/deadlines/upcoming?' + new URLSearchParams({ from: today }), { signal }),
  ])
  return { purchases, deadlines }
}

export function loadPurchase(request: ApiRequest, id: number, signal: AbortSignal) {
  return read<Purchase>(request, '/api/purchases/' + id, { signal })
}

export async function savePurchase(request: ApiRequest, input: PurchaseInput, id?: number) {
  const creating = id === undefined
  await request(creating ? '/api/purchases' : '/api/purchases/' + id, {
    method: creating ? 'POST' : 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(input),
  })
}

export async function deletePurchase(request: ApiRequest, id: number) {
  await request('/api/purchases/' + id, { method: 'DELETE' })
}

export function uploadReceipt(request: ApiRequest, purchaseId: number, file: File) {
  const body = new FormData()
  body.set('file', file)
  return read<ReceiptMetadata>(request, `/api/purchases/${purchaseId}/receipt`, { method: 'PUT', body })
}

export async function downloadReceipt(request: ApiRequest, purchaseId: number) {
  return (await request(`/api/purchases/${purchaseId}/receipt`)).blob()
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
