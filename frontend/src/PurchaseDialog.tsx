import { useEffect, useRef, useState } from 'react'
import type { FormEvent } from 'react'
import type { ApiRequest } from './api'
import { PurchaseReceipt } from './PurchaseReceipt'
import { deletePurchase, loadPurchase, localToday, savePurchase } from './purchases'
import type { Purchase } from './purchases'

type Props = {
  request: ApiRequest
  id: number | null
  onClose: () => void
  onWritten: (message: string) => void
}

export function PurchaseDialog({ request, id, onClose, onWritten }: Props) {
  const dialog = useRef<HTMLDialogElement>(null)
  const [purchase, setPurchase] = useState<Purchase>()
  const [loadError, setLoadError] = useState('')
  const [saving, setSaving] = useState(false)
  const [confirmDelete, setConfirmDelete] = useState(false)
  const [writeError, setWriteError] = useState('')
  const [dateDraft, setDateDraft] = useState<string>()
  const purchasedOn = dateDraft ?? purchase?.purchasedOn ?? localToday()

  useEffect(() => {
    const element = dialog.current
    const trigger = document.activeElement
    element?.showModal()
    return () => {
      element?.close()
      if (trigger instanceof HTMLElement && trigger.isConnected) trigger.focus()
    }
  }, [])

  useEffect(() => {
    if (id === null) return
    const controller = new AbortController()
    loadPurchase(request, id, controller.signal).then(row => {
      if (!controller.signal.aborted) setPurchase(row)
    }).catch((failure: unknown) => {
      if (!controller.signal.aborted) {
        setLoadError(failure instanceof Error ? failure.message : 'Couldn’t load this purchase.')
      }
    })
    return () => controller.abort()
  }, [id, request])

  async function write(operation: () => Promise<void>, notice: string) {
    setSaving(true)
    setWriteError('')
    try {
      await operation()
      onWritten(notice)
    } catch (failure) {
      setWriteError(failure instanceof Error ? failure.message : 'Please try again.')
      setSaving(false)
    }
  }

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (saving || confirmDelete) return
    const fields = new FormData(event.currentTarget)
    const itemName = String(fields.get('itemName') ?? '').trim()
    const merchant = String(fields.get('merchant') ?? '').trim()
    const merchantContactNo = String(fields.get('merchantContactNo') ?? '').trim() || null
    const returnBy = String(fields.get('returnBy') ?? '') || null
    const warrantyUntil = String(fields.get('warrantyUntil') ?? '') || null
    if (!itemName || !merchant) {
      setWriteError('Enter an item name and merchant.')
      return
    }
    if (!returnBy && !warrantyUntil) {
      setWriteError('Enter a return deadline or a warranty expiry date.')
      return
    }
    const returned = fields.get('returned') === 'on'
    void write(
      () => savePurchase(request, { itemName, merchant, merchantContactNo, purchasedOn, returnBy, warrantyUntil, returned }, id ?? undefined),
      id === null ? 'Purchase added.' : 'Purchase updated.',
    )
  }

  return (
    <dialog ref={dialog} aria-labelledby="dialog-title" onCancel={event => {
      event.preventDefault()
      if (!saving) onClose()
    }}>
      <header className="dialog-header">
        <h2 id="dialog-title">{id === null ? 'Add purchase' : 'Purchase details'}</h2>
        <button className="close-button" type="button" aria-label="Close" disabled={saving} onClick={onClose}>×</button>
      </header>
      {loadError ? (
        <p className="error" role="alert">{loadError}</p>
      ) : id !== null && !purchase ? (
        <p role="status">Loading purchase…</p>
      ) : (
        <form className="purchase-form" onSubmit={submit}>
          <fieldset disabled={saving || confirmDelete}>
            <label>Item name
              <input name="itemName" required maxLength={120} defaultValue={purchase?.itemName} autoFocus />
            </label>
            <label>Merchant
              <input name="merchant" required maxLength={100} defaultValue={purchase?.merchant} />
            </label>
            <div className="field-row">
              <label>Merchant phone <span className="optional">Optional</span>
                <input name="merchantContactNo" type="tel" defaultValue={purchase?.merchantContactNo ?? ''} />
              </label>
              <label>Purchase date
                <input name="purchasedOn" type="date" required value={purchasedOn}
                  onChange={event => setDateDraft(event.target.value)} />
              </label>
            </div>
            <div className="field-row">
              <label>Return deadline
                <input name="returnBy" type="date" min={purchasedOn} defaultValue={purchase?.returnBy ?? ''}
                  aria-describedby="deadline-hint" />
              </label>
              <label>Warranty expiry
                <input name="warrantyUntil" type="date" min={purchasedOn} defaultValue={purchase?.warrantyUntil ?? ''}
                  aria-describedby="deadline-hint" />
              </label>
            </div>
            <p className="hint" id="deadline-hint">Enter at least one deadline.</p>
            {purchase && (
              <label className="checkbox"><input name="returned" type="checkbox" defaultChecked={purchase.returned} />
                This item has been returned
              </label>
            )}
          </fieldset>
          {purchase && (
            <PurchaseReceipt request={request} purchaseId={purchase.id} initialReceipt={purchase.receipt}
              disabled={saving || confirmDelete} />
          )}
          {writeError && <p className="error" role="alert">{writeError}</p>}
          {confirmDelete && purchase ? (
            <div className="delete-panel">
              <p>Delete <strong>{purchase.itemName}</strong>, its saved deadlines, and any receipt?</p>
              <div className="dialog-actions">
                <button className="button secondary" type="button" disabled={saving}
                  onClick={() => setConfirmDelete(false)}>Keep purchase</button>
                <button className="button danger" type="button" disabled={saving}
                  onClick={() => void write(() => deletePurchase(request, purchase.id), 'Purchase deleted.')}>
                  {saving ? 'Deleting…' : 'Delete purchase'}
                </button>
              </div>
            </div>
          ) : (
            <div className="dialog-actions">
              {purchase && (
                <button className="delete-link" type="button" disabled={saving} onClick={() => {
                  setWriteError('')
                  setConfirmDelete(true)
                }}>Delete</button>
              )}
              <button className="button secondary" type="button" disabled={saving} onClick={onClose}>Cancel</button>
              <button className="button primary" type="submit" disabled={saving}>{saving ? 'Saving…' : 'Save purchase'}</button>
            </div>
          )}
        </form>
      )}
    </dialog>
  )
}
